@ApplicationModule(
        displayName = "Admission",
        allowedDependencies = {"pet", "client", "catalog", "scheduling", "shared", "audit"})
@NullMarked
package com.ramiaka.grooming.admission;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
