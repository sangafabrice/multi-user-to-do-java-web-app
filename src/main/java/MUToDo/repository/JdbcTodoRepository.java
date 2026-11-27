package MUToDo.repository;

import MUToDo.model.Todo;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link TodoRepository} backed by HSQLDB.
 */
public class JdbcTodoRepository implements TodoRepository {

    private static final String SELECT_COLUMNS =
            "id, user_id, title, description, completed, created_at, updated_at, due_date";
    private final DatabaseManager db;

    public JdbcTodoRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public List<Todo> findByUserId(long userId) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM todos WHERE user_id = ? ORDER BY completed ASC, id DESC";
        List<Todo> result = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to list todos for user", e);
        }
    }

    @Override
    public Optional<Todo> findById(long id) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM todos WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to fetch todo by id", e);
        }
    }

    @Override
    public Todo create(Todo todo) {
        String sql = "INSERT INTO todos (user_id, title, description, completed, created_at, updated_at, due_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, todo.getUserId());
            ps.setString(2, todo.getTitle());
            ps.setString(3, todo.getDescription());
            ps.setBoolean(4, todo.isCompleted());
            ps.setString(5, todo.getCreatedAt().toString());
            ps.setString(6, todo.getUpdatedAt().toString());
            setNullableDueDate(ps, 7, todo.getDueDate());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    return new Todo(
                            id,
                            todo.getUserId(),
                            todo.getTitle(),
                            todo.getDescription(),
                            todo.isCompleted(),
                            todo.getCreatedAt(),
                            todo.getUpdatedAt(),
                            todo.getDueDate());
                }
            }
            throw new IllegalStateException("Insert into todos did not return a generated ID");
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to create todo", e);
        }
    }

    @Override
    public Todo update(Todo todo) {
        String sql = "UPDATE todos SET title = ?, description = ?, completed = ?, updated_at = ?, due_date = ? "
                + "WHERE id = ? AND user_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, todo.getTitle());
            ps.setString(2, todo.getDescription());
            ps.setBoolean(3, todo.isCompleted());
            ps.setString(4, todo.getUpdatedAt().toString());
            setNullableDueDate(ps, 5, todo.getDueDate());
            ps.setLong(6, todo.getId());
            ps.setLong(7, todo.getUserId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new IllegalStateException("Todo update affected 0 rows for id=" + todo.getId());
            }
            return todo;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update todo", e);
        }
    }

    @Override
    public boolean deleteById(long id) {
        String sql = "DELETE FROM todos WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete todo", e);
        }
    }

    private static void setNullableDueDate(PreparedStatement ps, int index, LocalDate dueDate) throws SQLException {
        if (dueDate == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, dueDate.toString());
        }
    }

    private static Todo mapRow(ResultSet rs) throws SQLException {
        String dueDateStr = rs.getString("due_date");
        LocalDate dueDate = dueDateStr == null || dueDateStr.isEmpty() ? null : LocalDate.parse(dueDateStr);
        return new Todo(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getBoolean("completed"),
                Instant.parse(rs.getString("created_at")),
                Instant.parse(rs.getString("updated_at")),
                dueDate);
    }
}
