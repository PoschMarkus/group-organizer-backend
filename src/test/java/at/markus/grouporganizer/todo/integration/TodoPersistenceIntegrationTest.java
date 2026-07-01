package at.markus.grouporganizer.todo.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.group.domain.AppGroupRepository;
import at.markus.grouporganizer.group.domain.GroupMember;
import at.markus.grouporganizer.group.domain.GroupMemberRepository;
import at.markus.grouporganizer.group.domain.GroupMemberRole;
import at.markus.grouporganizer.todo.domain.Todo;
import at.markus.grouporganizer.todo.domain.TodoPriority;
import at.markus.grouporganizer.todo.domain.TodoRepository;
import at.markus.grouporganizer.todo.domain.TodoStatus;
import at.markus.grouporganizer.user.domain.AppUser;
import at.markus.grouporganizer.user.domain.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers
class TodoPersistenceIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:18-alpine");

    @DynamicPropertySource
    static void registerDataSourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private AppGroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository memberRepository;

    @Autowired
    private TodoRepository todoRepository;

    @Test
    void persistsTodoAgainstFlywaySchema() {
        AppUser owner = userRepository.save(new AppUser("owner@example.com", "Owner"));
        AppUser member = userRepository.save(new AppUser("member@example.com", "Member"));
        AppGroup group = groupRepository.save(new AppGroup("Family", null, owner));
        memberRepository.save(new GroupMember(group, owner, GroupMemberRole.OWNER));
        memberRepository.save(new GroupMember(group, member, GroupMemberRole.MEMBER));

        Instant dueAt = Instant.parse("2026-07-04T16:00:00Z");
        Todo todo = todoRepository.save(new Todo(
                group,
                "Milch kaufen",
                "Zwei Liter Vollmilch",
                TodoPriority.HIGH,
                member,
                dueAt,
                owner
        ));

        assertThat(todoRepository.findByIdAndGroupId(todo.getId(), group.getId()))
                .get()
                .satisfies(foundTodo -> {
                    assertThat(foundTodo.getGroup().getId()).isEqualTo(group.getId());
                    assertThat(foundTodo.getAssignedTo().getId()).isEqualTo(member.getId());
                    assertThat(foundTodo.getCreatedBy().getId()).isEqualTo(owner.getId());
                    assertThat(foundTodo.getStatus()).isEqualTo(TodoStatus.OPEN);
                    assertThat(foundTodo.getPriority()).isEqualTo(TodoPriority.HIGH);
                    assertThat(foundTodo.getDueAt()).isEqualTo(dueAt);
                });
    }
}
