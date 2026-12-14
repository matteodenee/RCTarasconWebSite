package fr.rctarascon.platform.shared.security;

import java.util.Optional;
import java.util.UUID;

public interface CurrentAccountProvider {

    Optional<UUID> currentAccountId();
}
