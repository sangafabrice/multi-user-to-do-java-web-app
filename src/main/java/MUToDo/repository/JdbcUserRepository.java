package MUToDo.repository;

import MUToDo.model.User;
import MUToDo.service.AppException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Optional;

/**
 * JDBC implementation of {@link UserRepository} backed by HSQLDB.
 */
public class JdbcUserRepository implements UserRepository {

    private static final String SELECT_COLUMNS = "id, username, email, password_hash, created_at";
    private final DatabaseManager db;

    public JdbcUserRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public Optional<User> findById(long id) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE id = ?";
        return findSingle(sql, id);
    }

    @Override
    public Optional<User> findByUsernameIgnoreCase(String username) {
        if (username == null) {
            return Optional.empty();
        }
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE username_lower = ?";
        return findSingle(sql, username.trim().toLowerCase());
    }

    @Override
    public Optional<User> findByEmailIgnoreCase(String email) {
        if (email == null) {
            return Optional.empty();
        }
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE email_lower = ?";
        return findSingle(sql, email.trim().toLowerCase());
    }

    @Override
    public boolean existsById(long id) {
        String sql = "SELECT 1 FROM users WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to verify user existence", e);
        }
    }

    @Override
    public User create(User user) {
        String sql = "INSERT INTO users (username, username_lower, email, email_lower, password_hash, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getUsername().toLowerCase());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getEmail().toLowerCase());
            ps.setString(5, user.getPasswordHash());
            ps.setString(6, user.getCreatedAt().toString());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    return new User(id, user.getUsername(), user.getEmail(), user.getPasswordHash(), user.getCreatedAt());
                }
            }
            throw new IllegalStateException("Insert into users did not return a generated ID");
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw AppException.conflict("Username or email is already registered.");
            }
            throw new IllegalStateException("Failed to create user", e);
        }
    }

    private Optional<User> findSingle(String sql, Object param) {
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param instanceof Long) {
                ps.setLong(1, (Long) param);
            } else {
                ps.setString(1, String.valueOf(param));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query user", e);
        }
    }

    private static User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("password_hash"),
                Instant.parse(rs.getString("created_at")));
    }
}
