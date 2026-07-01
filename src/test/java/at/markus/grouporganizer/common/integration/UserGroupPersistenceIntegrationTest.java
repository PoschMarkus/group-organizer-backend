package at.markus.grouporganizer.common.integration;

import static org.assertj.core.api.Assertions.assertThat;

import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.group.domain.AppGroupRepository;
import at.markus.grouporganizer.group.domain.GroupMember;
import at.markus.grouporganizer.group.domain.GroupMemberRepository;
import at.markus.grouporganizer.group.domain.GroupMemberRole;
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
class UserGroupPersistenceIntegrationTest {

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

    @Test
    void persistsUserGroupAndMembership() {
        AppUser user = userRepository.save(new AppUser("markus@example.com", "Markus"));
        AppGroup group = groupRepository.save(new AppGroup("Family", "Shared household", user));
        memberRepository.save(new GroupMember(group, user, GroupMemberRole.OWNER));

        assertThat(userRepository.findByEmailIgnoreCase("MARKUS@example.com"))
                .get()
                .satisfies(foundUser -> {
                    assertThat(foundUser.getId()).isEqualTo(user.getId());
                    assertThat(foundUser.getDisplayName()).isEqualTo("Markus");
                });
        assertThat(groupRepository.findById(group.getId()))
                .get()
                .satisfies(foundGroup -> {
                    assertThat(foundGroup.getId()).isEqualTo(group.getId());
                    assertThat(foundGroup.getName()).isEqualTo("Family");
                });
        assertThat(memberRepository.findByIdGroupIdOrderByJoinedAtAsc(group.getId()))
                .singleElement()
                .satisfies(member -> {
                    assertThat(member.getUser().getId()).isEqualTo(user.getId());
                    assertThat(member.getRole()).isEqualTo(GroupMemberRole.OWNER);
                });
    }
}
