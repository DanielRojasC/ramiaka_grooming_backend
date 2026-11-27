package com.ramiaka.grooming.catalog.model.ageunit;

import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(schema = "config", name = "age_unit")
public class AgeUnit extends BaseEntity {

    @Column(nullable = false, length = 30)
    private String name;

    @Column(nullable = false)
    private boolean active;

    protected AgeUnit() {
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
