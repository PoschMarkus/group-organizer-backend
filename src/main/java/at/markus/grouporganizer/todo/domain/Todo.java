package at.markus.grouporganizer.todo.domain;

import java.time.Instant;
import java.util.UUID;

import at.markus.grouporganizer.group.domain.AppGroup;
import at.markus.grouporganizer.user.domain.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "todo")
public class Todo {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private AppGroup group;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TodoStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TodoPriority priority;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private AppUser assignedTo;

    @Column(name = "due_at")
    private Instant dueAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private AppUser createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected Todo() {
    }

    public Todo(
            AppGroup group,
            String title,
            String description,
            TodoPriority priority,
            AppUser assignedTo,
            Instant dueAt,
            AppUser createdBy
    ) {
        this.id = UUID.randomUUID();
        this.group = group;
        this.title = title;
        this.description = description;
        this.status = TodoStatus.OPEN;
        this.priority = priority == null ? TodoPriority.MEDIUM : priority;
        this.assignedTo = assignedTo;
        this.dueAt = dueAt;
        this.createdBy = createdBy;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void updateDetails(
            String title,
            String description,
            TodoPriority priority,
            AppUser assignedTo,
            Instant dueAt
    ) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.assignedTo = assignedTo;
        this.dueAt = dueAt;
    }

    public void updateStatus(TodoStatus status) {
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public AppGroup getGroup() {
        return group;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TodoStatus getStatus() {
        return status;
    }

    public TodoPriority getPriority() {
        return priority;
    }

    public AppUser getAssignedTo() {
        return assignedTo;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
