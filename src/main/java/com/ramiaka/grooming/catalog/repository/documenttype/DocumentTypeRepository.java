package com.ramiaka.grooming.catalog.repository.documenttype;

import com.ramiaka.grooming.catalog.model.documenttype.DocumentType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentTypeRepository extends JpaRepository<DocumentType, Long> {

    List<DocumentType> findByActiveTrue();
}
