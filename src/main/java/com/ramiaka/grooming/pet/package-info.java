@ApplicationModule(
        displayName = "Pet",
        allowedDependencies = {"shared", "audit", "catalog", "client"})
@NullMarked
package com.ramiaka.grooming.pet;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
