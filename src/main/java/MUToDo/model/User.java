package MUToDo.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Domain entity representing an application user.
 */
public class User {

    private final long id;
    private final String username;
    private final String email;
    private final String passwordHash;
    private final Instant createdAt;

    public User(long id, String username, String email, String passwordHash, Instant createdAt) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username must not be empty.");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email must not be empty.");
        }
        if (passwordHash == null || passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("Password hash must not be empty.");
        }
        this.id = id;
        this.username = username.trim();
        this.email = email.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
