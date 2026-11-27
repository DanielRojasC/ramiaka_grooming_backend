@ApplicationModule(
        displayName = "Client",
        allowedDependencies = {"shared", "audit", "catalog"})
@NullMarked
package com.ramiaka.grooming.client;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
