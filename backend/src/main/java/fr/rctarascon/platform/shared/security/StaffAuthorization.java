package fr.rctarascon.platform.shared.security;

import java.util.UUID;

/** Identity-owned authorization port. Must be called within the caller's transaction. */
public interface StaffAuthorization {
    void requireStaff(UUID accountId, boolean mutation);
}
