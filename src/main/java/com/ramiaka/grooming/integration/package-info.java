@ApplicationModule(
        displayName = "Integration",
        allowedDependencies = {"auth", "scheduling", "shared", "audit"})
@NullMarked
package com.ramiaka.grooming.integration;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
