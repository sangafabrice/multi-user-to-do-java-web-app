package MUToDo;

import MUToDo.model.Todo;
import MUToDo.model.User;
import MUToDo.repository.TodoRepository;
import MUToDo.repository.UserRepository;
import MUToDo.service.AppException;
import MUToDo.service.TodoService;
import MUToDo.service.UserService;
import MUToDo.util.JsonUtil;
import MUToDo.util.PasswordUtil;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for domain rules, password security, JSON utilities, and multi-user isolation.
 */
public class MUToDoServiceTest {

    private UserService userService;
    private TodoService todoService;

    @Before
    public void setUp() {
        InMemoryUserRepo userRepo = new InMemoryUserRepo();
        InMemoryTodoRepo todoRepo = new InMemoryTodoRepo();
        userService = new UserService(userRepo);
        todoService = new TodoService(todoRepo, userRepo);
    }

    @Test
    public void passwordHashingUsesUniqueSaltsAndVerifiesCorrectly() {
        String h1 = PasswordUtil.hashPassword("SecretPass123", 10_000);
        String h2 = PasswordUtil.hashPassword("SecretPass123", 10_000);
        assertNotEquals(h1, h2);
        assertTrue(PasswordUtil.verifyPassword("SecretPass123", h1));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", h1));
    }

    @Test
    public void jsonRoundTripAndSafeUserDto() {
        User user = new User(1L, "alice", "alice@example.com", "secret-hash", Instant.parse("2026-01-01T00:00:00Z"));
        Map<String, Object> dto = JsonUtil.toUserDto(user);
        String json = JsonUtil.toJson(dto);
        assertFalse(json.contains("secret-hash"));

        Map<String, Object> parsed = JsonUtil.parseObject("{\"title\":\"Buy milk\",\"completed\":false}");
        assertEquals("Buy milk", JsonUtil.getString(parsed, "title"));
        assertEquals(Boolean.FALSE, JsonUtil.getBoolean(parsed, "completed"));
    }

    @Test
    public void registrationPreventsDuplicatesAndAllowsLoginByUsernameOrEmail() {
        User alice = userService.register("alice", "Alice@Example.com", "StrongPass1", "StrongPass1");
        assertEquals("alice@example.com", alice.getEmail());

        assertEquals(alice.getId(), userService.authenticate("alice", "StrongPass1").getId());
        assertEquals(alice.getId(), userService.authenticate("ALICE@example.com", "StrongPass1").getId());

        try {
            userService.register("ALICE", "other@example.com", "StrongPass1", "StrongPass1");
            fail("Expected duplicate username conflict");
        } catch (AppException e) {
            assertEquals(409, e.getStatusCode());
        }

        try {
            userService.authenticate("alice", "wrong-password");
            fail("Expected unauthorized error");
        } catch (AppException e) {
            assertEquals(401, e.getStatusCode());
        }
    }

    @Test
    public void todosEnforceOwnershipNonEmptyTitleAndTimestampUpdates() throws InterruptedException {
        User alice = userService.register("alice", "alice@example.com", "StrongPass1", "StrongPass1");
        User bob = userService.register("bob", "bob@example.com", "StrongPass2", "StrongPass2");

        try {
            todoService.createTodo(alice.getId(), "   ", "desc", null);
            fail("Expected blank title rejection");
        } catch (AppException e) {
            assertEquals(400, e.getStatusCode());
        }

        Todo created = todoService.createTodo(alice.getId(), "Write tests", "Unit and integration", "2026-12-01");
        assertEquals(alice.getId(), created.getUserId());
        assertFalse(created.isCompleted());
        Instant initialUpdatedAt = created.getUpdatedAt();

        Thread.sleep(5);
        Todo updated = todoService.setCompleted(alice.getId(), created.getId(), true);
        assertTrue(updated.isCompleted());
        assertTrue(updated.getUpdatedAt().isAfter(initialUpdatedAt));

        assertEquals(1, todoService.listTodos(alice.getId(), "completed").size());
        assertEquals(0, todoService.listTodos(alice.getId(), "pending").size());
        assertEquals(0, todoService.listTodos(bob.getId(), "all").size());

        try {
            todoService.getTodo(bob.getId(), created.getId());
            fail("Expected forbidden access for another user's todo");
        } catch (AppException e) {
            assertEquals(403, e.getStatusCode());
        }

        try {
            todoService.deleteTodo(bob.getId(), created.getId());
            fail("Expected forbidden delete for another user's todo");
        } catch (AppException e) {
            assertEquals(403, e.getStatusCode());
        }
    }

    private static final class InMemoryUserRepo implements UserRepository {
        private final AtomicLong seq = new AtomicLong(1);
        private final Map<Long, User> store = new ConcurrentHashMap<>();

        @Override
        public Optional<User> findById(long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<User> findByUsernameIgnoreCase(String username) {
            return store.values().stream().filter(u -> u.getUsername().equalsIgnoreCase(username)).findFirst();
        }

        @Override
        public Optional<User> findByEmailIgnoreCase(String email) {
            return store.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public boolean existsById(long id) {
            return store.containsKey(id);
        }

        @Override
        public User create(User user) {
            long id = seq.getAndIncrement();
            User saved = new User(id, user.getUsername(), user.getEmail(), user.getPasswordHash(), user.getCreatedAt());
            store.put(id, saved);
            return saved;
        }
    }

    private static final class InMemoryTodoRepo implements TodoRepository {
        private final AtomicLong seq = new AtomicLong(1);
        private final Map<Long, Todo> store = new ConcurrentHashMap<>();

        @Override
        public List<Todo> findByUserId(long userId) {
            List<Todo> list = new ArrayList<>();
            for (Todo todo : store.values()) {
                if (todo.getUserId() == userId) {
                    list.add(todo);
                }
            }
            return list;
        }

        @Override
        public Optional<Todo> findById(long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Todo create(Todo todo) {
            long id = seq.getAndIncrement();
            Todo saved = new Todo(
                    id,
                    todo.getUserId(),
                    todo.getTitle(),
                    todo.getDescription(),
                    todo.isCompleted(),
                    todo.getCreatedAt(),
                    todo.getUpdatedAt(),
                    todo.getDueDate());
            store.put(id, saved);
            return saved;
        }

        @Override
        public Todo update(Todo todo) {
            store.put(todo.getId(), todo);
            return todo;
        }

        @Override
        public boolean deleteById(long id) {
            return store.remove(id) != null;
        }
    }
}
