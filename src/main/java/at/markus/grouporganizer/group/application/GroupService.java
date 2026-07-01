package at.markus.grouporganizer.group.application;

import java.util.List;
import java.util.UUID;

import at.markus.grouporganizer.common.error.BadRequestException;
import at.markus.grouporganizer.common.error.ConflictException;
import at.markus.grouporganizer.common.error.ResourceNotFoundException;
import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.group.domain.AppGroupRepository;
import at.markus.grouporganizer.group.domain.GroupMember;
import at.markus.grouporganizer.group.domain.GroupMemberId;
import at.markus.grouporganizer.group.domain.GroupMemberRepository;
import at.markus.grouporganizer.group.domain.GroupMemberRole;
import at.markus.grouporganizer.user.domain.AppUser;
import at.markus.grouporganizer.user.domain.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GroupService {

    private final AppGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final AppUserRepository userRepository;

    public GroupService(
            AppGroupRepository groupRepository,
            GroupMemberRepository memberRepository,
            AppUserRepository userRepository
    ) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AppGroup createGroup(String name, String description, UUID createdByUserId) {
        AppUser creator = getExistingUser(createdByUserId);
        AppGroup group = groupRepository.save(new AppGroup(name, description, creator));
        memberRepository.save(new GroupMember(group, creator, GroupMemberRole.OWNER));
        return group;
    }

    @Transactional(readOnly = true)
    public AppGroup getGroup(UUID groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found"));
    }

    @Transactional
    public GroupMember addMember(UUID groupId, UUID userId, GroupMemberRole role) {
        if (role == GroupMemberRole.OWNER) {
            throw new BadRequestException("Members can only be added as ADMIN or MEMBER");
        }

        AppGroup group = getGroup(groupId);
        AppUser user = getExistingUser(userId);
        GroupMemberId memberId = new GroupMemberId(groupId, userId);
        if (memberRepository.existsById(memberId)) {
            throw new ConflictException("User is already a member of this group");
        }

        return memberRepository.save(new GroupMember(group, user, role));
    }

    @Transactional(readOnly = true)
    public List<GroupMember> getMembers(UUID groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResourceNotFoundException("Group not found");
        }
        return memberRepository.findByIdGroupIdOrderByJoinedAtAsc(groupId);
    }

    private AppUser getExistingUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
