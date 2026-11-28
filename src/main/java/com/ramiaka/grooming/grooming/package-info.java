@ApplicationModule(
        displayName = "Grooming",
        allowedDependencies = {"admission", "catalog", "pet", "client", "shared", "audit"})
@NullMarked
package com.ramiaka.grooming.grooming;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
