package at.markus.grouporganizer.user.api;

import java.time.Instant;
import java.util.UUID;

import at.markus.grouporganizer.user.domain.AppUser;

public record UserResponse(
        UUID id,
        String email,
        String displayName,
        boolean emailVerified,
        Instant createdAt,
        Instant updatedAt
) {
    static UserResponse from(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.isEmailVerified(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
