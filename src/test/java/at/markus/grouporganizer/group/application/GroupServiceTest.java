package at.markus.grouporganizer.group.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock
    private AppGroupRepository groupRepository;

    @Mock
    private GroupMemberRepository memberRepository;

    @Mock
    private AppUserRepository userRepository;

    @InjectMocks
    private GroupService groupService;

    @Test
    void createsGroupAndAddsCreatorAsOwner() {
        AppUser creator = new AppUser("markus@example.com", "Markus");
        when(userRepository.findById(creator.getId())).thenReturn(Optional.of(creator));
        when(groupRepository.save(any(AppGroup.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(memberRepository.save(any(GroupMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppGroup group = groupService.createGroup("Family", "Shared household", creator.getId());

        assertThat(group.getName()).isEqualTo("Family");
        assertThat(group.getCreatedBy()).isEqualTo(creator);

        ArgumentCaptor<GroupMember> memberCaptor = ArgumentCaptor.forClass(GroupMember.class);
        verify(memberRepository).save(memberCaptor.capture());
        assertThat(memberCaptor.getValue().getRole()).isEqualTo(GroupMemberRole.OWNER);
        assertThat(memberCaptor.getValue().getUser()).isEqualTo(creator);
    }

    @Test
    void addsMemberWithAdminRole() {
        AppUser creator = new AppUser("owner@example.com", "Owner");
        AppUser member = new AppUser("member@example.com", "Member");
        AppGroup group = new AppGroup("Family", null, creator);
        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        when(userRepository.findById(member.getId())).thenReturn(Optional.of(member));
        when(memberRepository.existsById(new GroupMemberId(group.getId(), member.getId()))).thenReturn(false);
        when(memberRepository.save(any(GroupMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GroupMember groupMember = groupService.addMember(group.getId(), member.getId(), GroupMemberRole.ADMIN);

        assertThat(groupMember.getRole()).isEqualTo(GroupMemberRole.ADMIN);
        assertThat(groupMember.getUser()).isEqualTo(member);
    }

    @Test
    void rejectsOwnerRoleWhenAddingMember() {
        assertThatThrownBy(() -> groupService.addMember(UUID.randomUUID(), UUID.randomUUID(), GroupMemberRole.OWNER))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Members can only be added as ADMIN or MEMBER");
    }

    @Test
    void rejectsDuplicateMembership() {
        AppUser creator = new AppUser("owner@example.com", "Owner");
        AppUser member = new AppUser("member@example.com", "Member");
        AppGroup group = new AppGroup("Family", null, creator);
        GroupMemberId memberId = new GroupMemberId(group.getId(), member.getId());
        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        when(userRepository.findById(member.getId())).thenReturn(Optional.of(member));
        when(memberRepository.existsById(memberId)).thenReturn(true);

        assertThatThrownBy(() -> groupService.addMember(group.getId(), member.getId(), GroupMemberRole.MEMBER))
                .isInstanceOf(ConflictException.class)
                .hasMessage("User is already a member of this group");
    }

    @Test
    void throwsNotFoundForUnknownGroupWhenAddingMember() {
        UUID groupId = UUID.randomUUID();
        when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.addMember(groupId, UUID.randomUUID(), GroupMemberRole.MEMBER))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Group not found");
    }

    @Test
    void throwsNotFoundForUnknownUserWhenCreatingGroup() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.createGroup("Family", null, userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found");
    }
}
