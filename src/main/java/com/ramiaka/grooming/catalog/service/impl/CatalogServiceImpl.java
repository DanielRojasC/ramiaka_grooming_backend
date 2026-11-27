package com.ramiaka.grooming.catalog.service.impl;

import com.ramiaka.grooming.catalog.controller.dto.BreedResponse;
import com.ramiaka.grooming.catalog.controller.dto.CoatTypeResponse;
import com.ramiaka.grooming.catalog.controller.dto.DocumentTypeResponse;
import com.ramiaka.grooming.catalog.controller.dto.PetSizeResponse;
import com.ramiaka.grooming.catalog.controller.dto.SexResponse;
import com.ramiaka.grooming.catalog.controller.dto.SpeciesResponse;
import com.ramiaka.grooming.catalog.exception.enums.CatalogError;
import com.ramiaka.grooming.catalog.repository.breed.BreedRepository;
import com.ramiaka.grooming.catalog.repository.coattype.CoatTypeRepository;
import com.ramiaka.grooming.catalog.repository.documenttype.DocumentTypeRepository;
import com.ramiaka.grooming.catalog.repository.petsize.PetSizeRepository;
import com.ramiaka.grooming.catalog.repository.sex.SexRepository;
import com.ramiaka.grooming.catalog.repository.species.SpeciesRepository;
import com.ramiaka.grooming.catalog.service.CatalogService;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {

    private final DocumentTypeRepository documentTypes;
    private final SpeciesRepository species;
    private final BreedRepository breeds;
    private final PetSizeRepository petSizes;
    private final CoatTypeRepository coatTypes;
    private final SexRepository sexes;

    public CatalogServiceImpl(
            DocumentTypeRepository documentTypes,
            SpeciesRepository species,
            BreedRepository breeds,
            PetSizeRepository petSizes,
            CoatTypeRepository coatTypes,
            SexRepository sexes) {
        this.documentTypes = documentTypes;
        this.species = species;
        this.breeds = breeds;
        this.petSizes = petSizes;
        this.coatTypes = coatTypes;
        this.sexes = sexes;
    }

    @Override
    public List<DocumentTypeResponse> listDocumentTypes() {
        return documentTypes.findByActiveTrue().stream()
                .map(DocumentTypeResponse::from)
                .toList();
    }

    @Override
    public List<SpeciesResponse> listSpecies() {
        return species.findByActiveTrue().stream().map(SpeciesResponse::from).toList();
    }

    @Override
    public List<BreedResponse> listBreeds(long speciesId) {
        if (!species.existsById(speciesId)) {
            throw new NotFoundException(CatalogError.SPECIES_NOT_FOUND);
        }
        return breeds.findBySpeciesIdAndActiveTrue(speciesId).stream()
                .map(BreedResponse::from)
                .toList();
    }

    @Override
    public List<PetSizeResponse> listPetSizes() {
        return petSizes.findByActiveTrue().stream().map(PetSizeResponse::from).toList();
    }

    @Override
    public List<CoatTypeResponse> listCoatTypes() {
        return coatTypes.findByActiveTrue().stream().map(CoatTypeResponse::from).toList();
    }

    @Override
    public List<SexResponse> listSexes() {
        return sexes.findByActiveTrue().stream().map(SexResponse::from).toList();
    }
}
