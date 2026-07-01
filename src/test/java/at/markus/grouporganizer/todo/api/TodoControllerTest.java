package at.markus.grouporganizer.todo.api;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import at.markus.grouporganizer.common.error.BadRequestException;
import at.markus.grouporganizer.common.error.ForbiddenException;
import at.markus.grouporganizer.common.error.GlobalExceptionHandler;
import at.markus.grouporganizer.common.error.ResourceNotFoundException;
import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.todo.application.TodoService;
import at.markus.grouporganizer.todo.domain.Todo;
import at.markus.grouporganizer.todo.domain.TodoPriority;
import at.markus.grouporganizer.todo.domain.TodoStatus;
import at.markus.grouporganizer.user.domain.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class TodoControllerTest {

    private TodoService todoService;
    private MockMvc mockMvc;
    private AppUser owner;
    private AppUser member;
    private AppGroup group;

    @BeforeEach
    void setUp() {
        todoService = Mockito.mock(TodoService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TodoController(todoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
        owner = new AppUser("owner@example.com", "Owner");
        member = new AppUser("member@example.com", "Member");
        group = new AppGroup("Family", null, owner);
    }

    @Test
    void createsTodo() throws Exception {
        Instant dueAt = Instant.parse("2026-07-04T16:00:00Z");
        Todo todo = new Todo(group, "Milch kaufen", "Zwei Liter", TodoPriority.MEDIUM, null, dueAt, owner);
        when(todoService.createTodo(group.getId(), "Milch kaufen", "Zwei Liter", TodoPriority.MEDIUM, null, dueAt, owner.getId()))
                .thenReturn(todo);

        mockMvc.perform(post("/api/v1/groups/{groupId}/todos", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Milch kaufen",
                                  "description": "Zwei Liter",
                                  "priority": "MEDIUM",
                                  "assignedToUserId": null,
                                  "dueAt": "2026-07-04T16:00:00Z",
                                  "createdByUserId": "%s"
                                }
                                """.formatted(owner.getId())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/groups/" + group.getId() + "/todos/" + todo.getId()))
                .andExpect(jsonPath("$.id").value(todo.getId().toString()))
                .andExpect(jsonPath("$.groupId").value(group.getId().toString()))
                .andExpect(jsonPath("$.title").value("Milch kaufen"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void listsTodosWithFilters() throws Exception {
        Instant dueBefore = Instant.parse("2026-07-05T00:00:00Z");
        Todo todo = new Todo(group, "Milch kaufen", null, TodoPriority.MEDIUM, member, dueBefore, owner);
        when(todoService.getTodos(group.getId(), TodoStatus.OPEN, member.getId(), dueBefore, false))
                .thenReturn(List.of(todo));

        mockMvc.perform(get("/api/v1/groups/{groupId}/todos", group.getId())
                        .param("status", "OPEN")
                        .param("assignedToUserId", member.getId().toString())
                        .param("dueBefore", "2026-07-05T00:00:00Z")
                        .param("includeCompleted", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].assignedToUserId").value(member.getId().toString()));
    }

    @Test
    void getsSingleTodo() throws Exception {
        Todo todo = new Todo(group, "Milch kaufen", null, TodoPriority.MEDIUM, null, null, owner);
        when(todoService.getTodo(group.getId(), todo.getId())).thenReturn(todo);

        mockMvc.perform(get("/api/v1/groups/{groupId}/todos/{todoId}", group.getId(), todo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(todo.getId().toString()));
    }

    @Test
    void updatesTodo() throws Exception {
        Instant dueAt = Instant.parse("2026-07-04T16:00:00Z");
        Todo todo = new Todo(group, "Brot kaufen", "Vollkorn", TodoPriority.HIGH, member, dueAt, owner);
        when(todoService.updateTodo(group.getId(), todo.getId(), "Brot kaufen", "Vollkorn", TodoPriority.HIGH, member.getId(), dueAt, owner.getId()))
                .thenReturn(todo);

        mockMvc.perform(put("/api/v1/groups/{groupId}/todos/{todoId}", group.getId(), todo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Brot kaufen",
                                  "description": "Vollkorn",
                                  "priority": "HIGH",
                                  "assignedToUserId": "%s",
                                  "dueAt": "2026-07-04T16:00:00Z",
                                  "actorUserId": "%s"
                                }
                                """.formatted(member.getId(), owner.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Brot kaufen"))
                .andExpect(jsonPath("$.assignedToUserId").value(member.getId().toString()));
    }

    @Test
    void changesStatus() throws Exception {
        Todo todo = new Todo(group, "Milch kaufen", null, TodoPriority.MEDIUM, null, null, owner);
        todo.updateStatus(TodoStatus.DONE);
        when(todoService.updateStatus(group.getId(), todo.getId(), TodoStatus.DONE, owner.getId())).thenReturn(todo);

        mockMvc.perform(patch("/api/v1/groups/{groupId}/todos/{todoId}/status", group.getId(), todo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "DONE",
                                  "actorUserId": "%s"
                                }
                                """.formatted(owner.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void deletesTodo() throws Exception {
        UUID todoId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/groups/{groupId}/todos/{todoId}", group.getId(), todoId)
                        .param("actorUserId", owner.getId().toString()))
                .andExpect(status().isNoContent());

        verify(todoService).deleteTodo(group.getId(), todoId, owner.getId());
    }

    @Test
    void returnsForbiddenForNonMember() throws Exception {
        when(todoService.createTodo(group.getId(), "Milch kaufen", null, TodoPriority.MEDIUM, null, null, owner.getId()))
                .thenThrow(new ForbiddenException("User is not a member of this group"));

        mockMvc.perform(post("/api/v1/groups/{groupId}/todos", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Milch kaufen",
                                  "priority": "MEDIUM",
                                  "createdByUserId": "%s"
                                }
                                """.formatted(owner.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("User is not a member of this group"));
    }

    @Test
    void returnsBadRequestForAssignmentToNonMember() throws Exception {
        when(todoService.createTodo(group.getId(), "Milch kaufen", null, TodoPriority.MEDIUM, member.getId(), null, owner.getId()))
                .thenThrow(new BadRequestException("Assigned user is not a member of this group"));

        mockMvc.perform(post("/api/v1/groups/{groupId}/todos", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Milch kaufen",
                                  "priority": "MEDIUM",
                                  "assignedToUserId": "%s",
                                  "createdByUserId": "%s"
                                }
                                """.formatted(member.getId(), owner.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Assigned user is not a member of this group"));
    }

    @Test
    void returnsNotFoundForUnknownTodo() throws Exception {
        UUID todoId = UUID.randomUUID();
        when(todoService.getTodo(group.getId(), todoId)).thenThrow(new ResourceNotFoundException("Todo not found"));

        mockMvc.perform(get("/api/v1/groups/{groupId}/todos/{todoId}", group.getId(), todoId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Todo not found"));
    }

    @Test
    void rejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/groups/{groupId}/todos", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "createdByUserId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)));
    }

    @Test
    void rejectsInvalidEnumValue() throws Exception {
        mockMvc.perform(post("/api/v1/groups/{groupId}/todos", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Milch kaufen",
                                  "priority": "URGENT",
                                  "createdByUserId": "%s"
                                }
                                """.formatted(owner.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request"));
    }
}
