package org.dogworld;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {

    @Test
    void modulesOnlyUseEachOthersPublicClasses() {
        ApplicationModules.of(DogWorldApplication.class).verify();
    }
}
