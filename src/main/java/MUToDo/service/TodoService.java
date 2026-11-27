package MUToDo.service;

import MUToDo.model.Todo;
import MUToDo.repository.TodoRepository;
import MUToDo.repository.UserRepository;
import MUToDo.util.ValidationUtil;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Business service enforcing Todo domain rules, ownership isolation, and lifecycle updates.
 */
public class TodoService {

    private final TodoRepository todoRepository;
    private final UserRepository userRepository;

    public TodoService(TodoRepository todoRepository, UserRepository userRepository) {
        this.todoRepository = todoRepository;
        this.userRepository = userRepository;
    }

    public List<Todo> listTodos(long authenticatedUserId, String statusFilter) {
        ensureUserExists(authenticatedUserId);
        List<Todo> all = todoRepository.findByUserId(authenticatedUserId);

        String normalized = ValidationUtil.trimToNull(statusFilter);
        if (normalized == null || "all".equalsIgnoreCase(normalized)) {
            return all;
        }
        boolean wantCompleted;
        if ("completed".equalsIgnoreCase(normalized)) {
            wantCompleted = true;
        } else if ("pending".equalsIgnoreCase(normalized)) {
            wantCompleted = false;
        } else {
            throw AppException.badRequest("Invalid status filter. Allowed values: all, pending, completed.");
        }

        List<Todo> filtered = new ArrayList<>();
        for (Todo todo : all) {
            if (todo.isCompleted() == wantCompleted) {
                filtered.add(todo);
            }
        }
        return filtered;
    }

    public Todo getTodo(long authenticatedUserId, long todoId) {
        ensureUserExists(authenticatedUserId);
        Todo todo = todoRepository.findById(todoId)
                .orElseThrow(() -> AppException.notFound("Todo not found."));
        if (!todo.isOwnedBy(authenticatedUserId)) {
            throw AppException.forbidden("You do not have permission to access this todo.");
        }
        return todo;
    }

    public Todo createTodo(long authenticatedUserId, String title, String description, String dueDateStr) {
        ensureUserExists(authenticatedUserId);
        String validTitle = ValidationUtil.requireNonEmptyTitle(title);
        String validDescription = ValidationUtil.normalizeDescription(description);
        LocalDate dueDate = ValidationUtil.parseOptionalDueDate(dueDateStr);

        Instant now = Instant.now();
        Todo todo = new Todo(0L, authenticatedUserId, validTitle, validDescription, false, now, now, dueDate);
        return todoRepository.create(todo);
    }

    public Todo updateTodo(
            long authenticatedUserId,
            long todoId,
            String title,
            String description,
            String dueDateStr,
            Boolean completed) {
        Todo todo = getTodo(authenticatedUserId, todoId);
        String validTitle = ValidationUtil.requireNonEmptyTitle(title);
        String validDescription = ValidationUtil.normalizeDescription(description);
        LocalDate dueDate = ValidationUtil.parseOptionalDueDate(dueDateStr);

        todo.updateDetails(validTitle, validDescription, dueDate, completed);
        return todoRepository.update(todo);
    }

    public Todo setCompleted(long authenticatedUserId, long todoId, boolean completed) {
        Todo todo = getTodo(authenticatedUserId, todoId);
        todo.markCompleted(completed);
        return todoRepository.update(todo);
    }

    public void deleteTodo(long authenticatedUserId, long todoId) {
        getTodo(authenticatedUserId, todoId);
        boolean deleted = todoRepository.deleteById(todoId);
        if (!deleted) {
            throw AppException.notFound("Todo not found.");
        }
    }

    private void ensureUserExists(long authenticatedUserId) {
        if (authenticatedUserId <= 0 || !userRepository.existsById(authenticatedUserId)) {
            throw AppException.unauthorized("Authenticated user does not exist.");
        }
    }
}
