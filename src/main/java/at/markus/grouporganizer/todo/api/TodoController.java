package at.markus.grouporganizer.todo.api;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import at.markus.grouporganizer.todo.application.TodoService;
import at.markus.grouporganizer.todo.domain.Todo;
import at.markus.grouporganizer.todo.domain.TodoStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/groups/{groupId}/todos")
@Validated
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @PostMapping
    public ResponseEntity<TodoResponse> createTodo(
            @PathVariable UUID groupId,
            @Valid @RequestBody CreateTodoRequest request
    ) {
        Todo todo = todoService.createTodo(
                groupId,
                request.title(),
                request.description(),
                request.priority(),
                request.assignedToUserId(),
                request.dueAt(),
                request.createdByUserId()
        );
        return ResponseEntity
                .created(URI.create("/api/v1/groups/" + groupId + "/todos/" + todo.getId()))
                .body(TodoResponse.from(todo));
    }

    @GetMapping
    public List<TodoResponse> getTodos(
            @PathVariable UUID groupId,
            @RequestParam(required = false) TodoStatus status,
            @RequestParam(required = false) UUID assignedToUserId,
            @RequestParam(required = false) Instant dueBefore,
            @RequestParam(defaultValue = "true") boolean includeCompleted
    ) {
        return todoService.getTodos(groupId, status, assignedToUserId, dueBefore, includeCompleted)
                .stream()
                .map(TodoResponse::from)
                .toList();
    }

    @GetMapping("/{todoId}")
    public TodoResponse getTodo(@PathVariable UUID groupId, @PathVariable UUID todoId) {
        return TodoResponse.from(todoService.getTodo(groupId, todoId));
    }

    @PutMapping("/{todoId}")
    public TodoResponse updateTodo(
            @PathVariable UUID groupId,
            @PathVariable UUID todoId,
            @Valid @RequestBody UpdateTodoRequest request
    ) {
        return TodoResponse.from(todoService.updateTodo(
                groupId,
                todoId,
                request.title(),
                request.description(),
                request.priority(),
                request.assignedToUserId(),
                request.dueAt(),
                request.actorUserId()
        ));
    }

    @PatchMapping("/{todoId}/status")
    public TodoResponse updateStatus(
            @PathVariable UUID groupId,
            @PathVariable UUID todoId,
            @Valid @RequestBody UpdateTodoStatusRequest request
    ) {
        return TodoResponse.from(todoService.updateStatus(groupId, todoId, request.status(), request.actorUserId()));
    }

    @DeleteMapping("/{todoId}")
    public ResponseEntity<Void> deleteTodo(
            @PathVariable UUID groupId,
            @PathVariable UUID todoId,
            @RequestParam @NotNull UUID actorUserId
    ) {
        todoService.deleteTodo(groupId, todoId, actorUserId);
        return ResponseEntity.noContent().build();
    }
}
