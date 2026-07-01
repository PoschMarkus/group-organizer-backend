package at.markus.grouporganizer.group.api;

import java.time.Instant;
import java.util.UUID;

import at.markus.grouporganizer.group.domain.GroupMember;
import at.markus.grouporganizer.group.domain.GroupMemberRole;

public record GroupMemberResponse(
        UUID groupId,
        UUID userId,
        GroupMemberRole role,
        Instant joinedAt
) {
    static GroupMemberResponse from(GroupMember member) {
        return new GroupMemberResponse(
                member.getGroup().getId(),
                member.getUser().getId(),
                member.getRole(),
                member.getJoinedAt()
        );
    }
}
