package MUToDo.repository;

import MUToDo.model.Todo;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link Todo} entities.
 */
public interface TodoRepository {

    List<Todo> findByUserId(long userId);

    Optional<Todo> findById(long id);

    Todo create(Todo todo);

    Todo update(Todo todo);

    boolean deleteById(long id);
}
