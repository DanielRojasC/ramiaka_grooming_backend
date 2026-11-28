@ApplicationModule(
        displayName = "Discharge",
        allowedDependencies = {"grooming", "admission", "scheduling", "pet", "client", "catalog", "shared", "audit"})
@NullMarked
package com.ramiaka.grooming.discharge;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
