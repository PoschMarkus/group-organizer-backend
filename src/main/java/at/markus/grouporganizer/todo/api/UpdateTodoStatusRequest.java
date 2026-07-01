package at.markus.grouporganizer.todo.api;

import java.util.UUID;

import at.markus.grouporganizer.todo.domain.TodoStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTodoStatusRequest(
        @NotNull
        TodoStatus status,

        @NotNull
        UUID actorUserId
) {
}
