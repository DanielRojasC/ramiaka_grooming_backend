package com.ramiaka.grooming.grooming.model.photo;

import com.ramiaka.grooming.catalog.model.phototype.PhotoType;
import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Maps {@code business.attention_photo} (session evidence; domain MediaFile subset). */
@Entity
@Table(schema = "business", name = "attention_photo")
public class SessionPhoto extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "attention_id", nullable = false, updatable = false)
    private @Nullable GroomingSession session;

    @Column(name = "pet_id", nullable = false, updatable = false)
    private Long petId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "photo_type_id", nullable = false, updatable = false)
    private @Nullable PhotoType photoType;

    @Column(name = "photo_url", nullable = false, columnDefinition = "text")
    private String photoUrl;

    @Column(length = 200)
    private @Nullable String caption;

    @Column(name = "taken_at", nullable = false)
    private Instant takenAt;

    @Column(name = "created_by")
    private @Nullable Long createdBy;

    protected SessionPhoto() {
        this.petId = 0L;
        this.photoUrl = "";
        this.takenAt = Instant.EPOCH;
    }

    public static SessionPhoto after(
            GroomingSession session,
            PhotoType photoType,
            String photoUrl,
            Instant takenAt,
            @Nullable Long createdBy,
            @Nullable String caption) {
        var photo = new SessionPhoto();
        photo.session = session;
        photo.petId = session.getPetId();
        photo.photoType = photoType;
        photo.photoUrl = photoUrl;
        photo.takenAt = takenAt;
        photo.createdBy = createdBy;
        photo.caption = blankToNull(caption);
        return photo;
    }

    public GroomingSession requireSession() {
        return Objects.requireNonNull(session, "session");
    }

    public Long getPetId() {
        return petId;
    }

    public PhotoType requirePhotoType() {
        return Objects.requireNonNull(photoType, "photoType");
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public @Nullable String getCaption() {
        return caption;
    }

    public Instant getTakenAt() {
        return takenAt;
    }

    public @Nullable Long getCreatedBy() {
        return createdBy;
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        if (value == null) {
            return null;
        }
        var trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
