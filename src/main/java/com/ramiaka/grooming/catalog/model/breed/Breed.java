package com.ramiaka.grooming.catalog.model.breed;

import com.ramiaka.grooming.catalog.model.species.Species;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "config", name = "breeds")
public class Breed extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "specie_id", nullable = false)
    private @Nullable Species species;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private boolean active;

    protected Breed() {
        this.species = null;
        this.name = "";
        this.active = true;
    }

    public Species getSpecies() {
        return Objects.requireNonNull(species, "species");
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
