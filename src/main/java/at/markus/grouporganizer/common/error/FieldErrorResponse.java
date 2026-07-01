package at.markus.grouporganizer.common.error;

public record FieldErrorResponse(
        String field,
        String message
) {
}
