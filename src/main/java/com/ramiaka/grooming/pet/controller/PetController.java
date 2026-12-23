package com.ramiaka.grooming.pet.controller;

import com.ramiaka.grooming.pet.controller.dto.CreatePetRequest;
import com.ramiaka.grooming.pet.controller.dto.PetDetailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoResponse;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoThumbnailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetSummaryResponse;
import com.ramiaka.grooming.pet.controller.dto.ProfilePhotoSize;
import com.ramiaka.grooming.pet.controller.dto.UpdatePetRequest;
import com.ramiaka.grooming.pet.service.PetService;
import com.ramiaka.grooming.shared.web.ApiHeaders;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.shared.web.ListStatus;
import com.ramiaka.grooming.shared.web.PageRequests;
import com.ramiaka.grooming.shared.web.dto.VersionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.ServletWebRequest;

@RestController
@RequestMapping(ApiPaths.PETS)
@Tag(name = "Mascotas", description = "Consulta y edición de mascotas")
public class PetController {

    private static final Set<String> SORTABLE = Set.of("name", "createdAt");
    /** Present on 200 and 304, so Spring Security's no-cache header writer leaves it alone. */
    private static final String PROFILE_PHOTO_CACHE_CONTROL = "private, max-age=86400";

    private static final String X_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";

    private final PetService pets;

    public PetController(PetService pets) {
        this.pets = pets;
    }

    @GetMapping
    @Operation(summary = "Lista paginada de mascotas con búsqueda libre")
    public PagedModel<PetSummaryResponse> list(
            @RequestParam(required = false) @Nullable String q,
            @RequestParam(defaultValue = "ACTIVE") ListStatus status,
            @RequestParam(required = false) @Nullable Long clientId,
            @ParameterObject Pageable pageable) {
        return new PagedModel<>(pets.list(q, status, clientId, PageRequests.sanitize(pageable, SORTABLE)));
    }

    @PostMapping
    @Operation(summary = "Registra una mascota para un propietario existente")
    public ResponseEntity<PetDetailResponse> create(
            @Valid @RequestBody CreatePetRequest request,
            @RequestHeader(ApiHeaders.IDEMPOTENCY_KEY) UUID idempotencyKey) {
        var created = pets.create(request, idempotencyKey);
        return ResponseEntity.created(URI.create(ApiPaths.PETS + "/" + created.id()))
                .body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una mascota (activa o inactiva)")
    public PetDetailResponse get(@PathVariable Long id) {
        return pets.get(id);
    }

    /**
     * No {@code produces}: the preset Content-Type skips Accept negotiation for the bytes, while errors stay
     * negotiable as {@code application/problem+json} for clients sending {@code Accept: application/json}.
     */
    @GetMapping("/{id}/profile-photo")
    @Operation(
            summary = "Foto de perfil de una mascota en binario (activa o inactiva); admite If-None-Match",
            parameters = {
                @Parameter(
                        name = "v",
                        in = ParameterIn.QUERY,
                        description = "profilePhotoVersion para cambiar la URL cuando cambia la foto; se ignora",
                        schema = @Schema(type = "string")),
                @Parameter(
                        name = "size",
                        in = ParameterIn.QUERY,
                        description = "original (defecto) o thumb: JPEG con el lado menor de hasta 160 px y ETag"
                                + " \"<version>-thumb\". Si no se puede generar, se sirve el original con ese ETag; si el"
                                + " fallo es transitorio, el original sin ETag y con Cache-Control: no-store",
                        schema =
                                @Schema(
                                        type = "string",
                                        allowableValues = {"original", "thumb"},
                                        defaultValue = "original"))
            },
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Bytes de la foto (miniatura JPEG con size=thumb). Cache-Control: private,"
                                + " max-age=86400; no-store y sin ETag en el fallback transitorio de size=thumb",
                        content = {
                            @Content(
                                    mediaType = MediaType.IMAGE_JPEG_VALUE,
                                    schema = @Schema(type = "string", format = "binary")),
                            @Content(
                                    mediaType = MediaType.IMAGE_PNG_VALUE,
                                    schema = @Schema(type = "string", format = "binary"))
                        }),
                @ApiResponse(responseCode = "304", description = "La foto no cambió (If-None-Match)"),
                @ApiResponse(
                        responseCode = "400",
                        description = "VALIDATION_FAILED (id no numérico o size inválido)",
                        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE)),
                @ApiResponse(
                        responseCode = "404",
                        description = "PET_NOT_FOUND o PET_PROFILE_PHOTO_NOT_FOUND",
                        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE))
            })
    public ResponseEntity<byte[]> getProfilePhoto(
            @PathVariable Long id,
            @Parameter(hidden = true) @RequestParam(defaultValue = "original") ProfilePhotoSize size,
            HttpServletRequest request) {
        var photo = pets.getProfilePhoto(id);
        if (size == ProfilePhotoSize.ORIGINAL) {
            return profilePhoto("\"" + photo.version() + "\"", photo);
        }
        var eTag = "\"" + photo.version() + "-thumb\"";
        // Response-less check: same If-None-Match rules as Spring MVC, decided before rendering the thumbnail.
        if (new ServletWebRequest(request).checkNotModified(eTag)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .eTag(eTag)
                    .header(HttpHeaders.CACHE_CONTROL, PROFILE_PHOTO_CACHE_CONTROL)
                    .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
                    .build();
        }
        return switch (pets.getProfilePhotoThumbnail(photo)) {
            case PetProfilePhotoThumbnailResponse.Generated generated ->
                profilePhoto(
                        eTag,
                        new PetProfilePhotoResponse(generated.content(), MediaType.IMAGE_JPEG_VALUE, photo.version()));
            case PetProfilePhotoThumbnailResponse.Unavailable _ -> profilePhoto(eTag, photo);
            // Not cacheable: the browser must not keep the original as if it were the thumbnail.
            case PetProfilePhotoThumbnailResponse.Busy _ ->
                ResponseEntity.ok()
                        .header(HttpHeaders.CACHE_CONTROL, "no-store")
                        .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
                        .contentType(MediaType.parseMediaType(photo.mediaType()))
                        .body(photo.content());
        };
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita una mascota (reemplazo completo con control de versión)")
    public PetDetailResponse update(@PathVariable Long id, @Valid @RequestBody UpdatePetRequest request) {
        return pets.update(id, request);
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Desactiva una mascota (idempotente; no borra su historial)")
    public PetDetailResponse deactivate(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return pets.deactivate(id, request.version());
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Reactiva una mascota (idempotente)")
    public PetDetailResponse reactivate(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return pets.reactivate(id, request.version());
    }

    private static ResponseEntity<byte[]> profilePhoto(String eTag, PetProfilePhotoResponse photo) {
        return ResponseEntity.ok()
                .eTag(eTag)
                .header(HttpHeaders.CACHE_CONTROL, PROFILE_PHOTO_CACHE_CONTROL)
                .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
                .contentType(MediaType.parseMediaType(photo.mediaType()))
                .body(photo.content());
    }
}
