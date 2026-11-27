package com.ramiaka.grooming.catalog.model.offeringcategory;

import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(schema = "config", name = "service_category")
public class OfferingCategory extends BaseEntity {

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false)
    private boolean active;

    protected OfferingCategory() {
        this.name = "";
        this.active = true;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
