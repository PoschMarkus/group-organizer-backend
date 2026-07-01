package at.markus.grouporganizer.group.api;

import java.util.UUID;

import at.markus.grouporganizer.group.domain.GroupMemberRole;
import jakarta.validation.constraints.NotNull;

public record AddGroupMemberRequest(
        @NotNull
        UUID userId,

        @NotNull
        GroupMemberRole role
) {
}
