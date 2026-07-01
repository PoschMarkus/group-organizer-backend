package at.markus.grouporganizer.group.domain;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMemberRepository extends JpaRepository<GroupMember, GroupMemberId> {

    List<GroupMember> findByIdGroupIdOrderByJoinedAtAsc(UUID groupId);

    boolean existsByIdGroupIdAndIdUserId(UUID groupId, UUID userId);
}
