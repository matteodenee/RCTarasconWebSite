package fr.rctarascon.platform.members;

import fr.rctarascon.platform.members.api.MemberAccess;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MemberAccessService implements MemberAccess {
    private final MemberRepository members;
    MemberAccessService(MemberRepository members) { this.members = members; }
    @Override @Transactional(readOnly = true)
    public State state(UUID memberId) {
        return members.findById(memberId).map(MemberEntity::accessState)
                .orElse(new State("INACTIVE", "PENDING"));
    }
}
