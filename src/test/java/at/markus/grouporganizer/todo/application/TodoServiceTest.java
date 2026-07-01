package at.markus.grouporganizer.todo.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import at.markus.grouporganizer.common.error.BadRequestException;
import at.markus.grouporganizer.common.error.ForbiddenException;
import at.markus.grouporganizer.common.error.ResourceNotFoundException;
import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.group.domain.AppGroupRepository;
import at.markus.grouporganizer.group.domain.GroupMemberRepository;
import at.markus.grouporganizer.todo.domain.Todo;
import at.markus.grouporganizer.todo.domain.TodoPriority;
import at.markus.grouporganizer.todo.domain.TodoRepository;
import at.markus.grouporganizer.todo.domain.TodoStatus;
import at.markus.grouporganizer.user.domain.AppUser;
import at.markus.grouporganizer.user.domain.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private TodoRepository todoRepository;

    @Mock
    private AppGroupRepository groupRepository;

    @Mock
    private AppUserRepository userRepository;

    @Mock
    private GroupMemberRepository memberRepository;

    @InjectMocks
    private TodoService todoService;

    private AppUser owner;
    private AppUser member;
    private AppUser outsider;
    private AppGroup group;

    @BeforeEach
    void setUp() {
        owner = new AppUser("owner@example.com", "Owner");
        member = new AppUser("member@example.com", "Member");
        outsider = new AppUser("outsider@example.com", "Outsider");
        group = new AppGroup("Family", null, owner);
    }

    @Test
    void groupCreatorCreatesTodo() {
        stubGroup();
        stubUser(owner);
        stubMembership(owner, true);
        when(todoRepository.save(org.mockito.ArgumentMatchers.any(Todo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Todo todo = todoService.createTodo(
                group.getId(),
                "Milch kaufen",
                "Zwei Liter",
                TodoPriority.MEDIUM,
                null,
                Instant.parse("2026-07-04T16:00:00Z"),
                owner.getId()
        );

        assertThat(todo.getGroup()).isEqualTo(group);
        assertThat(todo.getCreatedBy()).isEqualTo(owner);
        assertThat(todo.getStatus()).isEqualTo(TodoStatus.OPEN);
        assertThat(todo.getPriority()).isEqualTo(TodoPriority.MEDIUM);
    }

    @Test
    void anotherGroupMemberCreatesTodo() {
        stubGroup();
        stubUser(member);
        stubMembership(member, true);
        when(todoRepository.save(org.mockito.ArgumentMatchers.any(Todo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Todo todo = todoService.createTodo(
                group.getId(),
                "Brot kaufen",
                null,
                null,
                null,
                null,
                member.getId()
        );

        assertThat(todo.getCreatedBy()).isEqualTo(member);
        assertThat(todo.getPriority()).isEqualTo(TodoPriority.MEDIUM);
    }

    @Test
    void nonMemberCannotCreateTodo() {
        stubGroup();
        stubUser(outsider);
        stubMembership(outsider, false);

        assertThatThrownBy(() -> todoService.createTodo(
                group.getId(),
                "Milch kaufen",
                null,
                TodoPriority.MEDIUM,
                null,
                null,
                outsider.getId()
        ))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User is not a member of this group");
    }

    @Test
    void assignsTodoToGroupMember() {
        stubGroup();
        stubUser(owner);
        stubUser(member);
        stubMembership(owner, true);
        stubMembership(member, true);
        when(todoRepository.save(org.mockito.ArgumentMatchers.any(Todo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Todo todo = todoService.createTodo(
                group.getId(),
                "Milch kaufen",
                null,
                TodoPriority.HIGH,
                member.getId(),
                null,
                owner.getId()
        );

        assertThat(todo.getAssignedTo()).isEqualTo(member);
    }

    @Test
    void rejectsAssignmentToNonMember() {
        stubGroup();
        stubUser(owner);
        stubUser(outsider);
        stubMembership(owner, true);
        stubMembership(outsider, false);

        assertThatThrownBy(() -> todoService.createTodo(
                group.getId(),
                "Milch kaufen",
                null,
                TodoPriority.HIGH,
                outsider.getId(),
                null,
                owner.getId()
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Assigned user is not a member of this group");
    }

    @Test
    void getsTodosWithFilters() {
        Instant dueBefore = Instant.parse("2026-07-05T00:00:00Z");
        Todo todo = new Todo(group, "Milch kaufen", null, TodoPriority.MEDIUM, member, dueBefore, owner);
        when(groupRepository.existsById(group.getId())).thenReturn(true);
        stubUser(member);
        stubMembership(member, true);
        when(todoRepository.findGroupTodos(group.getId(), TodoStatus.OPEN, member.getId(), dueBefore, false))
                .thenReturn(List.of(todo));

        List<Todo> todos = todoService.getTodos(group.getId(), TodoStatus.OPEN, member.getId(), dueBefore, false);

        assertThat(todos).containsExactly(todo);
    }

    @Test
    void updatesTodoAndRemovesAssignment() {
        Todo todo = new Todo(group, "Milch kaufen", null, TodoPriority.MEDIUM, member, null, owner);
        stubGroup();
        stubUser(owner);
        stubMembership(owner, true);
        when(todoRepository.findByIdAndGroupId(todo.getId(), group.getId())).thenReturn(Optional.of(todo));

        Todo updated = todoService.updateTodo(
                group.getId(),
                todo.getId(),
                "Brot kaufen",
                "Vollkorn",
                TodoPriority.LOW,
                null,
                null,
                owner.getId()
        );

        assertThat(updated.getTitle()).isEqualTo("Brot kaufen");
        assertThat(updated.getDescription()).isEqualTo("Vollkorn");
        assertThat(updated.getPriority()).isEqualTo(TodoPriority.LOW);
        assertThat(updated.getAssignedTo()).isNull();
    }

    @Test
    void changesStatusToDone() {
        Todo todo = new Todo(group, "Milch kaufen", null, TodoPriority.MEDIUM, null, null, owner);
        stubGroup();
        stubUser(owner);
        stubMembership(owner, true);
        when(todoRepository.findByIdAndGroupId(todo.getId(), group.getId())).thenReturn(Optional.of(todo));

        Todo updated = todoService.updateStatus(group.getId(), todo.getId(), TodoStatus.DONE, owner.getId());

        assertThat(updated.getStatus()).isEqualTo(TodoStatus.DONE);
    }

    @Test
    void deletesTodo() {
        Todo todo = new Todo(group, "Milch kaufen", null, TodoPriority.MEDIUM, null, null, owner);
        stubGroup();
        stubUser(owner);
        stubMembership(owner, true);
        when(todoRepository.findByIdAndGroupId(todo.getId(), group.getId())).thenReturn(Optional.of(todo));

        todoService.deleteTodo(group.getId(), todo.getId(), owner.getId());

        verify(todoRepository).delete(todo);
    }

    @Test
    void rejectsTodoFromWrongGroup() {
        UUID otherGroupId = UUID.randomUUID();
        UUID todoId = UUID.randomUUID();
        when(groupRepository.findById(otherGroupId)).thenReturn(Optional.of(new AppGroup("Other", null, owner)));
        when(todoRepository.findByIdAndGroupId(todoId, otherGroupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.getTodo(otherGroupId, todoId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Todo not found");
    }

    private void stubGroup() {
        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
    }

    private void stubUser(AppUser user) {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
    }

    private void stubMembership(AppUser user, boolean exists) {
        when(memberRepository.existsByIdGroupIdAndIdUserId(group.getId(), user.getId())).thenReturn(exists);
    }
}
