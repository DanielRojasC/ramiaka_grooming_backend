package com.ramiaka.grooming.client.repository.client;

import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.client.model.client.Client;
import com.ramiaka.grooming.client.model.client.DuplicateCandidate;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientRepository extends JpaRepository<Client, Long>, JpaSpecificationExecutor<Client> {

    boolean existsByDocumentType_IdAndDocumentNumber(Long documentTypeId, String documentNumber);

    boolean existsByDocumentType_IdAndDocumentNumberAndIdNot(Long documentTypeId, String documentNumber, Long id);

    /** Row lock for writes guarded by the {@code updatedAt} version token (R15). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Client c where c.id = :id")
    Optional<Client> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select new com.ramiaka.grooming.client.model.client.DuplicateCandidate(
                c.id, c.firstName, c.lastName, c.primaryPhone)
            from Client c
            where c.primaryPhone = :phone
               or (lower(c.firstName) = lower(:firstName) and lower(c.lastName) = lower(:lastName))
            order by c.createdAt desc
            """)
    List<DuplicateCandidate> findPossibleDuplicates(
            @Param("phone") String phone,
            @Param("firstName") String firstName,
            @Param("lastName") String lastName,
            Limit limit);

    @Query("""
            select new com.ramiaka.grooming.client.ClientContact(
                c.id, concat(c.firstName, ' ', c.lastName), c.primaryPhone)
            from Client c
            where c.id in :ids
            """)
    List<ClientContact> findContactsByIdIn(@Param("ids") Collection<Long> ids);
}
