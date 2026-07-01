package at.markus.grouporganizer.group.api;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import at.markus.grouporganizer.common.error.BadRequestException;
import at.markus.grouporganizer.common.error.ConflictException;
import at.markus.grouporganizer.common.error.GlobalExceptionHandler;
import at.markus.grouporganizer.common.error.ResourceNotFoundException;
import at.markus.grouporganizer.group.application.GroupService;
import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.group.domain.GroupMember;
import at.markus.grouporganizer.group.domain.GroupMemberRole;
import at.markus.grouporganizer.user.domain.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class GroupControllerTest {

    private GroupService groupService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        groupService = Mockito.mock(GroupService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new GroupController(groupService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createsGroup() throws Exception {
        AppUser creator = new AppUser("owner@example.com", "Owner");
        AppGroup group = new AppGroup("Family", "Shared household", creator);
        when(groupService.createGroup("Family", "Shared household", creator.getId())).thenReturn(group);

        mockMvc.perform(post("/api/v1/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Family",
                                  "description": "Shared household",
                                  "createdByUserId": "%s"
                                }
                                """.formatted(creator.getId())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/groups/" + group.getId()))
                .andExpect(jsonPath("$.id").value(group.getId().toString()))
                .andExpect(jsonPath("$.createdByUserId").value(creator.getId().toString()));
    }

    @Test
    void addsMember() throws Exception {
        AppUser creator = new AppUser("owner@example.com", "Owner");
        AppUser member = new AppUser("member@example.com", "Member");
        AppGroup group = new AppGroup("Family", null, creator);
        GroupMember groupMember = new GroupMember(group, member, GroupMemberRole.MEMBER);
        when(groupService.addMember(group.getId(), member.getId(), GroupMemberRole.MEMBER)).thenReturn(groupMember);

        mockMvc.perform(post("/api/v1/groups/{groupId}/members", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "role": "MEMBER"
                                }
                                """.formatted(member.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.groupId").value(group.getId().toString()))
                .andExpect(jsonPath("$.userId").value(member.getId().toString()))
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void returnsMembers() throws Exception {
        AppUser creator = new AppUser("owner@example.com", "Owner");
        AppUser member = new AppUser("member@example.com", "Member");
        AppGroup group = new AppGroup("Family", null, creator);
        when(groupService.getMembers(group.getId()))
                .thenReturn(List.of(new GroupMember(group, creator, GroupMemberRole.OWNER),
                        new GroupMember(group, member, GroupMemberRole.ADMIN)));

        mockMvc.perform(get("/api/v1/groups/{groupId}/members", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].role").value("OWNER"))
                .andExpect(jsonPath("$[1].role").value("ADMIN"));
    }

    @Test
    void returnsBadRequestWhenAddingOwner() throws Exception {
        AppUser creator = new AppUser("owner@example.com", "Owner");
        AppUser member = new AppUser("member@example.com", "Member");
        AppGroup group = new AppGroup("Family", null, creator);
        when(groupService.addMember(group.getId(), member.getId(), GroupMemberRole.OWNER))
                .thenThrow(new BadRequestException("Members can only be added as ADMIN or MEMBER"));

        mockMvc.perform(post("/api/v1/groups/{groupId}/members", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "role": "OWNER"
                                }
                                """.formatted(member.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Members can only be added as ADMIN or MEMBER"));
    }

    @Test
    void returnsConflictForDuplicateMembership() throws Exception {
        AppUser creator = new AppUser("owner@example.com", "Owner");
        AppUser member = new AppUser("member@example.com", "Member");
        AppGroup group = new AppGroup("Family", null, creator);
        when(groupService.addMember(group.getId(), member.getId(), GroupMemberRole.MEMBER))
                .thenThrow(new ConflictException("User is already a member of this group"));

        mockMvc.perform(post("/api/v1/groups/{groupId}/members", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "role": "MEMBER"
                                }
                                """.formatted(member.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("User is already a member of this group"));
    }

    @Test
    void returnsNotFoundForUnknownGroup() throws Exception {
        UUID groupId = UUID.randomUUID();
        when(groupService.getGroup(groupId)).thenThrow(new ResourceNotFoundException("Group not found"));

        mockMvc.perform(get("/api/v1/groups/{groupId}", groupId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Group not found"));
    }

    @Test
    void returnsNotFoundForUnknownUserWhenAddingMember() throws Exception {
        UUID groupId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(groupService.addMember(groupId, userId, GroupMemberRole.MEMBER))
                .thenThrow(new ResourceNotFoundException("User not found"));

        mockMvc.perform(post("/api/v1/groups/{groupId}/members", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "role": "MEMBER"
                                }
                                """.formatted(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void rejectsInvalidGroupRequest() throws Exception {
        mockMvc.perform(post("/api/v1/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "description": "",
                                  "createdByUserId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)));
    }
}
