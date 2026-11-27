package com.ramiaka.grooming.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.ramiaka.grooming.auth.repository.user.UserRepository;
import com.ramiaka.grooming.catalog.repository.breed.BreedRepository;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.catalog.repository.offeringstep.OfferingStepRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CatalogMappingIT {

    @Autowired
    DocumentTypeRepository documentTypes;

    @Autowired
    BreedRepository breeds;

    @Autowired
    OfferingStepRepository offeringSteps;

    @Autowired
    UserRepository users;

    @Test
    void documentTypeCcIsPresent() {
        var cc = documentTypes.findById(1L);
        assertThat(cc).isPresent();
        assertThat(cc.get().getCode()).isEqualTo("CC");
        assertThat(cc.get().isActive()).isTrue();
    }

    @Test
    void adminUserDocumentTypeIsCcWhenPresent() {
        users.findByEmail("admin@ramiaka.local").ifPresent(admin -> {
            assertThat(admin.getDocumentType().getCode()).isEqualTo("CC");
        });
    }

    @Test
    void breedsHaveSpecies() {
        var all = breeds.findAll();
        assertThat(all).isNotEmpty();
        assertThat(all).allSatisfy(breed -> assertThat(breed.getSpecies()).isNotNull());
    }

    @Test
    void offeringStepsHaveCategory() {
        var all = offeringSteps.findAll();
        assertThat(all).isNotEmpty();
        assertThat(all).allSatisfy(step -> assertThat(step.getCategory()).isNotNull());
    }
}
