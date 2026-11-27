package MUToDo.repository;

import MUToDo.model.User;
import java.util.Optional;

/**
 * Persistence contract for {@link User} entities.
 */
public interface UserRepository {

    Optional<User> findById(long id);

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsById(long id);

    User create(User user);
}
