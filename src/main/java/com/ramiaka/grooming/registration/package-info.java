@ApplicationModule(
        displayName = "Registration",
        allowedDependencies = {"shared", "audit", "client", "pet", "catalog"})
@NullMarked
package com.ramiaka.grooming.registration;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
