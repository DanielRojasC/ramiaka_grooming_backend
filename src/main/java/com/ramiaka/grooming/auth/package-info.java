@ApplicationModule(
        displayName = "Auth",
        allowedDependencies = {"shared", "audit", "catalog"})
@NullMarked
package com.ramiaka.grooming.auth;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
