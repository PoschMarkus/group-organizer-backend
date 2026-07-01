package at.markus.grouporganizer.todo.api;

import java.time.Instant;
import java.util.UUID;

import at.markus.grouporganizer.todo.domain.Todo;
import at.markus.grouporganizer.todo.domain.TodoPriority;
import at.markus.grouporganizer.todo.domain.TodoStatus;

public record TodoResponse(
        UUID id,
        UUID groupId,
        String title,
        String description,
        TodoStatus status,
        TodoPriority priority,
        UUID assignedToUserId,
        Instant dueAt,
        UUID createdByUserId,
        Instant createdAt,
        Instant updatedAt
) {
    static TodoResponse from(Todo todo) {
        UUID assignedToUserId = todo.getAssignedTo() == null ? null : todo.getAssignedTo().getId();
        return new TodoResponse(
                todo.getId(),
                todo.getGroup().getId(),
                todo.getTitle(),
                todo.getDescription(),
                todo.getStatus(),
                todo.getPriority(),
                assignedToUserId,
                todo.getDueAt(),
                todo.getCreatedBy().getId(),
                todo.getCreatedAt(),
                todo.getUpdatedAt()
        );
    }
}
