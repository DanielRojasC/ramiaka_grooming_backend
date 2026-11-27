package com.ramiaka.grooming.catalog.model.offeringstep;

import com.ramiaka.grooming.catalog.model.offeringcategory.OfferingCategory;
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
@Table(schema = "config", name = "service_step")
public class OfferingStep extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "service_category_id", nullable = false)
    private @Nullable OfferingCategory category;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false)
    private boolean active;

    protected OfferingStep() {
        this.category = null;
        this.name = "";
        this.active = true;
    }

    public OfferingCategory getCategory() {
        return Objects.requireNonNull(category, "category");
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
