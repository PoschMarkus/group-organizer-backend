package at.markus.grouporganizer.todo.api;

import java.time.Instant;
import java.util.UUID;

import at.markus.grouporganizer.todo.domain.TodoPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTodoRequest(
        @NotBlank
        @Size(max = 200)
        String title,

        @Size(max = 2000)
        String description,

        @NotNull
        TodoPriority priority,

        UUID assignedToUserId,

        Instant dueAt,

        @NotNull
        UUID actorUserId
) {
}
