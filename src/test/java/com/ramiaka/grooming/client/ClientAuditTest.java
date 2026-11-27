package com.ramiaka.grooming.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.catalog.model.documenttype.DocumentType;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.client.controller.dto.UpdateClientRequest;
import com.ramiaka.grooming.client.model.client.Client;
import com.ramiaka.grooming.client.repository.client.ClientRepository;
import com.ramiaka.grooming.client.service.impl.ClientServiceImpl;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/** R14 — audit events carry field names and ids only, and are skipped for no-ops (CA-20). */
class ClientAuditTest {

    private static final long CLIENT_ID = 77L;

    private final ClientRepository clients = mock(ClientRepository.class);
    private final DocumentTypeRepository documentTypes = mock(DocumentTypeRepository.class);
    private final AuditRecorder audit = mock(AuditRecorder.class);
    private final ClientServiceImpl service = new ClientServiceImpl(clients, documentTypes, audit);

    private DocumentType documentType;
    private Client client;
    private String version;

    @BeforeEach
    void setUp() {
        documentType = mock(DocumentType.class);
        given(documentType.getId()).willReturn(1L);
        given(documentType.isActive()).willReturn(true);
        client = Client.register(
                "Ana",
                "Pérez",
                documentType,
                "1020304050",
                "3001234567",
                null,
                "ana@example.com",
                "Calle 1 # 2-3",
                null,
                null,
                null);
        var updatedAt = Instant.parse("2026-11-27T22:51:03.123456Z").truncatedTo(ChronoUnit.MICROS);
        ReflectionTestUtils.setField(client, "id", CLIENT_ID);
        ReflectionTestUtils.setField(client, "updatedAt", updatedAt);
        version = updatedAt.toString();
        given(clients.findByIdForUpdate(CLIENT_ID)).willReturn(Optional.of(client));
    }

    private UpdateClientRequest request(String firstName, String address) {
        return new UpdateClientRequest(
                firstName,
                "Pérez",
                1L,
                "1020304050",
                "3001234567",
                null,
                "ana@example.com",
                address,
                null,
                null,
                null,
                version);
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateAuditsOnlyTheNamesOfTheChangedFields_CA20_R14() {
        service.update(CLIENT_ID, request("Laura", "Carrera 7 # 8-9"));

        var metadata = ArgumentCaptor.forClass(Map.class);
        verify(audit).record(eq(AuditAction.UPDATED), eq("Client"), eq(CLIENT_ID), metadata.capture());
        assertThat(metadata.getValue()).containsOnlyKeys("changedFields");
        assertThat((List<String>) metadata.getValue().get("changedFields")).containsExactly("firstName", "address");
        assertThat(metadata.getValue().toString()).doesNotContain("Laura", "Carrera", "1020304050");
    }

    @Test
    void noOpUpdateEmitsNoAuditEvent_CA13_CA20() {
        service.update(CLIENT_ID, request("Ana", "Calle 1 # 2-3"));

        verifyNoInteractions(audit);
    }

    @Test
    void deactivateAndReactivateAuditIdsOnly_CA20_R14() {
        service.deactivate(CLIENT_ID, version);
        verify(audit).record(eq(AuditAction.DEACTIVATED), eq("Client"), eq(CLIENT_ID), eq(Map.of()));

        var reactivateVersion = client.versionToken();
        service.reactivate(CLIENT_ID, reactivateVersion);
        verify(audit).record(eq(AuditAction.REACTIVATED), eq("Client"), eq(CLIENT_ID), eq(Map.of()));
    }

    @Test
    void idempotentActivationEmitsNoAuditEvent_CA18_CA20() {
        service.reactivate(CLIENT_ID, "2020-01-01T00:00:00Z");

        verifyNoInteractions(audit);
        verify(clients, never()).flush();
        assertThat(client.isActive()).isTrue();
    }
}
