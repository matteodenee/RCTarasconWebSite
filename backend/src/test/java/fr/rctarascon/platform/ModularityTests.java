package fr.rctarascon.platform;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

    @Test
    void moduleDependenciesRespectDeclaredBoundaries() {
        ApplicationModules.of(PlatformApplication.class).verify();
    }
}
