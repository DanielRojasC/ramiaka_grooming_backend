package com.ramiaka.grooming.catalog.service;

import com.ramiaka.grooming.catalog.controller.dto.BreedResponse;
import com.ramiaka.grooming.catalog.controller.dto.CoatTypeResponse;
import com.ramiaka.grooming.catalog.controller.dto.DocumentTypeResponse;
import com.ramiaka.grooming.catalog.controller.dto.PetSizeResponse;
import com.ramiaka.grooming.catalog.controller.dto.SexResponse;
import com.ramiaka.grooming.catalog.controller.dto.SpeciesResponse;
import java.util.List;

public interface CatalogService {

    List<DocumentTypeResponse> listDocumentTypes();

    List<SpeciesResponse> listSpecies();

    List<BreedResponse> listBreeds(long speciesId);

    List<PetSizeResponse> listPetSizes();

    List<CoatTypeResponse> listCoatTypes();

    List<SexResponse> listSexes();
}
