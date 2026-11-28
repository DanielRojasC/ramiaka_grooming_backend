@ApplicationModule(
        displayName = "Scheduling",
        allowedDependencies = {"pet", "client", "catalog", "shared", "audit"})
@NullMarked
package com.ramiaka.grooming.scheduling;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
