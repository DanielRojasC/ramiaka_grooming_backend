package com.ramiaka.grooming.client.service.impl;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.client.ClientSnapshot;
import com.ramiaka.grooming.client.NewClientCommand;
import com.ramiaka.grooming.client.controller.dto.ClientDetailResponse;
import com.ramiaka.grooming.client.controller.dto.ClientSummaryResponse;
import com.ramiaka.grooming.client.controller.dto.UpdateClientRequest;
import com.ramiaka.grooming.client.exception.enums.ClientError;
import com.ramiaka.grooming.client.model.client.Client;
import com.ramiaka.grooming.client.model.client.DuplicateCandidate;
import com.ramiaka.grooming.client.repository.client.ClientIdView;
import com.ramiaka.grooming.client.repository.client.ClientRepository;
import com.ramiaka.grooming.client.repository.client.ClientSpecifications;
import com.ramiaka.grooming.client.service.ClientService;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.web.ListStatus;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.SearchTerm;
import com.ramiaka.grooming.shared.web.VersionParam;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ClientServiceImpl implements ClientService {

    private static final String ENTITY = "Client";
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.asc("lastName"));
    private static final Set<String> TEXT_SORTS = Set.of("lastName", "firstName");

    private final ClientRepository clients;
    private final DocumentTypeRepository documentTypes;
    private final AuditRecorder audit;

    public ClientServiceImpl(ClientRepository clients, DocumentTypeRepository documentTypes, AuditRecorder audit) {
        this.clients = clients;
        this.documentTypes = documentTypes;
        this.audit = audit;
    }

    @Override
    @Transactional
    public ClientSnapshot create(NewClientCommand command) {
        var documentType = documentTypes
                .findById(command.documentTypeId())
                .filter(dt -> dt.isActive())
                .orElseThrow(() -> new BusinessRuleException(ClientError.CATALOG_ENTRY_NOT_FOUND));

        var documentNumber = command.documentNumber().strip();
        if (clients.existsByDocumentType_IdAndDocumentNumber(command.documentTypeId(), documentNumber)) {
            throw new ConflictException(ClientError.CLIENT_DOCUMENT_EXISTS);
        }

        var phone = Client.normalizePhone(command.primaryPhone());
        if (!command.confirmDuplicate()) {
            var duplicates = clients.findPossibleDuplicates(
                    phone, command.firstName().strip(), command.lastName().strip(), Limit.of(5));
            if (!duplicates.isEmpty()) {
                throw new ConflictException(
                        ClientError.POSSIBLE_DUPLICATE_CLIENT,
                        duplicates.stream()
                                .map(DuplicateCandidate::toConflictItem)
                                .toList());
            }
        }

        var client = clients.save(Client.register(
                command.firstName(),
                command.lastName(),
                documentType,
                documentNumber,
                phone,
                command.secondaryPhone(),
                command.email(),
                command.address(),
                command.neighborhood(),
                command.city(),
                command.notes()));
        clients.flush();

        audit.record(
                AuditAction.CREATED,
                ENTITY,
                client.getId(),
                Map.of(
                        "firstName", client.getFirstName(),
                        "lastName", client.getLastName(),
                        "documentTypeId", client.getDocumentTypeId()));

        return toSnapshot(client);
    }

    @Override
    public Page<ClientSummaryResponse> list(@Nullable String query, ListStatus status, Pageable pageable) {
        var term = SearchTerm.parse(query);
        var stablePage = PageRequests.withStableSort(pageable, DEFAULT_SORT, TEXT_SORTS);
        return clients.findAll(ClientSpecifications.of(term, status.activeFilter()), stablePage)
                .map(ClientSummaryResponse::from);
    }

    @Override
    public ClientDetailResponse get(Long id) {
        return ClientDetailResponse.from(
                clients.findById(id).orElseThrow(() -> new NotFoundException(ClientError.CLIENT_NOT_FOUND)));
    }

    @Override
    @Transactional
    public ClientDetailResponse update(Long id, UpdateClientRequest request) {
        var expected = VersionParam.parse(request.version());
        var client =
                clients.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException(ClientError.CLIENT_NOT_FOUND));
        client.verifyVersion(expected);

        var documentType = client.getDocumentTypeId().equals(request.documentTypeId())
                ? client.getDocumentType()
                : documentTypes
                        .findById(request.documentTypeId())
                        .filter(dt -> dt.isActive())
                        .orElseThrow(() -> new BusinessRuleException(ClientError.CATALOG_ENTRY_NOT_FOUND));

        var documentNumber = request.documentNumber().strip();
        var documentChanged = !client.getDocumentTypeId().equals(documentType.getId())
                || !client.getDocumentNumber().equals(documentNumber);
        if (documentChanged
                && clients.existsByDocumentType_IdAndDocumentNumberAndIdNot(
                        documentType.getId(), documentNumber, client.getId())) {
            throw new ConflictException(ClientError.CLIENT_DOCUMENT_EXISTS);
        }

        var changed = client.update(
                documentType,
                request.firstName(),
                request.lastName(),
                documentNumber,
                request.primaryPhone(),
                request.secondaryPhone(),
                request.email(),
                request.address(),
                request.neighborhood(),
                request.city(),
                request.notes());
        if (changed.isEmpty()) {
            return ClientDetailResponse.from(client);
        }

        clients.flush();
        audit.record(AuditAction.UPDATED, ENTITY, client.getId(), Map.of("changedFields", List.copyOf(changed)));
        return ClientDetailResponse.from(client);
    }

    @Override
    @Transactional
    public ClientDetailResponse deactivate(Long id, String version) {
        return changeActivation(id, version, false);
    }

    @Override
    @Transactional
    public ClientDetailResponse reactivate(Long id, String version) {
        return changeActivation(id, version, true);
    }

    private ClientDetailResponse changeActivation(Long id, String version, boolean activate) {
        var expected = VersionParam.parse(version);
        var client =
                clients.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException(ClientError.CLIENT_NOT_FOUND));
        if (client.isActive() == activate) {
            return ClientDetailResponse.from(client);
        }

        client.verifyVersion(expected);
        if (activate) {
            client.reactivate();
        } else {
            client.deactivate();
        }
        clients.flush();
        audit.record(activate ? AuditAction.REACTIVATED : AuditAction.DEACTIVATED, ENTITY, client.getId(), Map.of());
        return ClientDetailResponse.from(client);
    }

    @Override
    public List<Long> findIdsMatching(String term) {
        return clients.findBy(
                ClientSpecifications.matching(term),
                q -> q.as(ClientIdView.class).stream().map(ClientIdView::getId).toList());
    }

    @Override
    public Map<Long, ClientContact> findContactsByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return clients.findContactsByIdIn(ids).stream()
                .collect(Collectors.toUnmodifiableMap(ClientContact::id, Function.identity()));
    }

    @Override
    public ClientContact requireExisting(long clientId) {
        var contacts = findContactsByIds(List.of(clientId));
        var contact = contacts.get(clientId);
        if (contact == null) {
            throw new NotFoundException(ClientError.CLIENT_NOT_FOUND);
        }
        return contact;
    }

    private static ClientSnapshot toSnapshot(Client client) {
        return new ClientSnapshot(
                client.getId(),
                client.getFirstName(),
                client.getLastName(),
                client.getDocumentTypeId(),
                client.getDocumentNumber(),
                client.getPrimaryPhone(),
                client.getSecondaryPhone(),
                client.getEmail(),
                client.getAddress(),
                client.getNeighborhood(),
                client.getCity(),
                client.getNotes(),
                client.isActive());
    }
}
