package at.markus.grouporganizer.todo.application;

import java.time.Instant;
import java.util.List;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TodoService {

    private final TodoRepository todoRepository;
    private final AppGroupRepository groupRepository;
    private final AppUserRepository userRepository;
    private final GroupMemberRepository memberRepository;

    public TodoService(
            TodoRepository todoRepository,
            AppGroupRepository groupRepository,
            AppUserRepository userRepository,
            GroupMemberRepository memberRepository
    ) {
        this.todoRepository = todoRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional
    public Todo createTodo(
            UUID groupId,
            String title,
            String description,
            TodoPriority priority,
            UUID assignedToUserId,
            Instant dueAt,
            UUID createdByUserId
    ) {
        AppGroup group = getExistingGroup(groupId);
        AppUser creator = getExistingUser(createdByUserId);
        requireMember(groupId, createdByUserId);
        AppUser assignedTo = getAssignableUser(groupId, assignedToUserId);

        return todoRepository.save(new Todo(group, title, description, priority, assignedTo, dueAt, creator));
    }

    @Transactional(readOnly = true)
    public List<Todo> getTodos(
            UUID groupId,
            TodoStatus status,
            UUID assignedToUserId,
            Instant dueBefore,
            boolean includeCompleted
    ) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResourceNotFoundException("Group not found");
        }
        if (assignedToUserId != null) {
            getExistingUser(assignedToUserId);
            requireAssignableMember(groupId, assignedToUserId);
        }
        return todoRepository.findGroupTodos(groupId, status, assignedToUserId, dueBefore, includeCompleted);
    }

    @Transactional(readOnly = true)
    public Todo getTodo(UUID groupId, UUID todoId) {
        getExistingGroup(groupId);
        return getExistingTodoInGroup(groupId, todoId);
    }

    @Transactional
    public Todo updateTodo(
            UUID groupId,
            UUID todoId,
            String title,
            String description,
            TodoPriority priority,
            UUID assignedToUserId,
            Instant dueAt,
            UUID actorUserId
    ) {
        getExistingGroup(groupId);
        getExistingUser(actorUserId);
        requireMember(groupId, actorUserId);
        Todo todo = getExistingTodoInGroup(groupId, todoId);
        AppUser assignedTo = getAssignableUser(groupId, assignedToUserId);

        todo.updateDetails(title, description, priority, assignedTo, dueAt);
        return todo;
    }

    @Transactional
    public Todo updateStatus(UUID groupId, UUID todoId, TodoStatus status, UUID actorUserId) {
        getExistingGroup(groupId);
        getExistingUser(actorUserId);
        requireMember(groupId, actorUserId);
        Todo todo = getExistingTodoInGroup(groupId, todoId);

        todo.updateStatus(status);
        return todo;
    }

    @Transactional
    public void deleteTodo(UUID groupId, UUID todoId, UUID actorUserId) {
        getExistingGroup(groupId);
        getExistingUser(actorUserId);
        requireMember(groupId, actorUserId);
        Todo todo = getExistingTodoInGroup(groupId, todoId);

        todoRepository.delete(todo);
    }

    private AppGroup getExistingGroup(UUID groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found"));
    }

    private AppUser getExistingUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Todo getExistingTodoInGroup(UUID groupId, UUID todoId) {
        return todoRepository.findByIdAndGroupId(todoId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Todo not found"));
    }

    private void requireMember(UUID groupId, UUID userId) {
        if (!memberRepository.existsByIdGroupIdAndIdUserId(groupId, userId)) {
            throw new ForbiddenException("User is not a member of this group");
        }
    }

    private void requireAssignableMember(UUID groupId, UUID userId) {
        if (!memberRepository.existsByIdGroupIdAndIdUserId(groupId, userId)) {
            throw new BadRequestException("Assigned user is not a member of this group");
        }
    }

    private AppUser getAssignableUser(UUID groupId, UUID assignedToUserId) {
        if (assignedToUserId == null) {
            return null;
        }
        AppUser assignedTo = getExistingUser(assignedToUserId);
        requireAssignableMember(groupId, assignedToUserId);
        return assignedTo;
    }
}
