package MUToDo.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity representing a user-owned Todo item and its business invariants.
 */
public class Todo {

    private final long id;
    private final long userId;
    private String title;
    private String description;
    private boolean completed;
    private final Instant createdAt;
    private Instant updatedAt;
    private LocalDate dueDate;

    public Todo(
            long id,
            long userId,
            String title,
            String description,
            boolean completed,
            Instant createdAt,
            Instant updatedAt,
            LocalDate dueDate) {
        if (userId <= 0) {
            throw new IllegalArgumentException("Todo must belong to an existing user.");
        }
        this.id = id;
        this.userId = userId;
        setTitle(title);
        setDescription(description);
        this.completed = completed;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.dueDate = dueDate;
    }

    /**
     * Enforces ownership: only the owning user may access or modify this Todo.
     */
    public boolean isOwnedBy(long requestingUserId) {
        return this.userId == requestingUserId;
    }

    /**
     * Updates mutable Todo details and refreshes the modification timestamp.
     */
    public void updateDetails(String newTitle, String newDescription, LocalDate newDueDate, Boolean newCompleted) {
        setTitle(newTitle);
        setDescription(newDescription);
        this.dueDate = newDueDate;
        if (newCompleted != null) {
            this.completed = newCompleted;
        }
        this.updatedAt = Instant.now();
    }

    /**
     * Updates completion status and refreshes the modification timestamp.
     */
    public void markCompleted(boolean completed) {
        this.completed = completed;
        this.updatedAt = Instant.now();
    }

    private void setTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Todo title must not be empty.");
        }
        this.title = title.trim();
    }

    private void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public long getId() {
        return id;
    }

    public long getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isCompleted() {
        return completed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }
}
