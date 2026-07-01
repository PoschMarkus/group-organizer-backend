package at.markus.grouporganizer.group.api;

import java.time.Instant;
import java.util.UUID;

import at.markus.grouporganizer.group.domain.AppGroup;

public record GroupResponse(
        UUID id,
        String name,
        String description,
        UUID createdByUserId,
        Instant createdAt,
        Instant updatedAt
) {
    static GroupResponse from(AppGroup group) {
        return new GroupResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                group.getCreatedBy().getId(),
                group.getCreatedAt(),
                group.getUpdatedAt()
        );
    }
}
