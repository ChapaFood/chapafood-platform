package com.restosuite;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulithArchitectureTest {

    @Test
    void verifiesModularArchitectureWithoutCyclesOrIllegalAccess() {
        ApplicationModules modules = ApplicationModules.of(RestoSuiteApplication.class);
        modules.verify();
    }
}
