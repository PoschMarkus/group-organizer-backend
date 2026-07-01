package at.markus.grouporganizer.common.api;

import java.time.Instant;

public record ApiInfoResponse(
        String application,
        String status,
        Instant serverTime
) {
}
