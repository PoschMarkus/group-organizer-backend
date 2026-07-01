package at.markus.grouporganizer.todo.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TodoRepository extends JpaRepository<Todo, UUID> {

    @Query("""
            select t
            from Todo t
            where t.group.id = :groupId
              and (:status is null or t.status = :status)
              and (:assignedToUserId is null or t.assignedTo.id = :assignedToUserId)
              and (:dueBefore is null or t.dueAt < :dueBefore)
              and (:includeCompleted = true or t.status <> at.markus.grouporganizer.todo.domain.TodoStatus.DONE)
            order by
              case when t.status = at.markus.grouporganizer.todo.domain.TodoStatus.DONE then 1 else 0 end,
              case when t.dueAt is null then 1 else 0 end,
              t.dueAt asc,
              t.createdAt desc
            """)
    List<Todo> findGroupTodos(
            @Param("groupId") UUID groupId,
            @Param("status") TodoStatus status,
            @Param("assignedToUserId") UUID assignedToUserId,
            @Param("dueBefore") Instant dueBefore,
            @Param("includeCompleted") boolean includeCompleted
    );

    @Query("""
            select t
            from Todo t
            where t.id = :todoId and t.group.id = :groupId
            """)
    Optional<Todo> findByIdAndGroupId(@Param("todoId") UUID todoId, @Param("groupId") UUID groupId);
}
