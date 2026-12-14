package fr.rctarascon.platform.members.api;

import java.util.UUID;

/** Minimal access state, never a member dossier or a family relationship. */
public interface MemberAccess {
    State state(UUID memberId);
    record State(String status, String validationStatus) {
        public boolean verified() {
            return "ACTIVE".equals(status) && "VERIFIED".equals(validationStatus);
        }
    }
}
