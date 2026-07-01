package at.markus.grouporganizer.group.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import at.markus.grouporganizer.group.application.GroupService;
import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.group.domain.GroupMember;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@Valid @RequestBody CreateGroupRequest request) {
        AppGroup group = groupService.createGroup(request.name(), request.description(), request.createdByUserId());
        return ResponseEntity
                .created(URI.create("/api/v1/groups/" + group.getId()))
                .body(GroupResponse.from(group));
    }

    @GetMapping("/{groupId}")
    public GroupResponse getGroup(@PathVariable UUID groupId) {
        return GroupResponse.from(groupService.getGroup(groupId));
    }

    @PostMapping("/{groupId}/members")
    public ResponseEntity<GroupMemberResponse> addMember(
            @PathVariable UUID groupId,
            @Valid @RequestBody AddGroupMemberRequest request
    ) {
        GroupMember member = groupService.addMember(groupId, request.userId(), request.role());
        return ResponseEntity
                .created(URI.create("/api/v1/groups/" + groupId + "/members/" + request.userId()))
                .body(GroupMemberResponse.from(member));
    }

    @GetMapping("/{groupId}/members")
    public List<GroupMemberResponse> getMembers(@PathVariable UUID groupId) {
        return groupService.getMembers(groupId).stream()
                .map(GroupMemberResponse::from)
                .toList();
    }
}
