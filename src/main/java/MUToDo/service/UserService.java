package MUToDo.service;

import MUToDo.model.User;
import MUToDo.repository.UserRepository;
import MUToDo.util.PasswordUtil;
import MUToDo.util.ValidationUtil;
import java.time.Instant;
import java.util.Optional;

/**
 * Business service for user registration, authentication, and lookup.
 */
public class UserService {

    // Precomputed dummy hash used to keep authentication timing uniform when a user is not found.
    private static final String DUMMY_HASH = PasswordUtil.hashPassword("dummy-password-for-timing-mitigation");

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User register(String username, String email, String password, String confirmPassword) {
        String validUsername = ValidationUtil.requireValidUsername(username);
        String validEmail = ValidationUtil.requireValidEmail(email);
        String validPassword = ValidationUtil.requireValidPassword(password);

        if (confirmPassword != null && !validPassword.equals(confirmPassword)) {
            throw AppException.badRequest("Password and confirmation do not match.");
        }
        if (userRepository.findByUsernameIgnoreCase(validUsername).isPresent()) {
            throw AppException.conflict("Username is already taken.");
        }
        if (userRepository.findByEmailIgnoreCase(validEmail).isPresent()) {
            throw AppException.conflict("Email address is already registered.");
        }

        String passwordHash = PasswordUtil.hashPassword(validPassword);
        User newUser = new User(0L, validUsername, validEmail, passwordHash, Instant.now());
        return userRepository.create(newUser);
    }

    public User authenticate(String identifier, String password) {
        String trimmedIdentifier = ValidationUtil.trimToNull(identifier);
        if (trimmedIdentifier == null || password == null || password.isEmpty()) {
            throw AppException.badRequest("Username/email and password are required.");
        }

        Optional<User> userOpt = trimmedIdentifier.contains("@")
                ? userRepository.findByEmailIgnoreCase(trimmedIdentifier)
                : userRepository.findByUsernameIgnoreCase(trimmedIdentifier);

        if (!userOpt.isPresent()) {
            userOpt = trimmedIdentifier.contains("@")
                    ? userRepository.findByUsernameIgnoreCase(trimmedIdentifier)
                    : userRepository.findByEmailIgnoreCase(trimmedIdentifier);
        }

        if (!userOpt.isPresent()) {
            PasswordUtil.verifyPassword(password, DUMMY_HASH);
            throw AppException.unauthorized("Invalid username/email or password.");
        }

        User user = userOpt.get();
        if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw AppException.unauthorized("Invalid username/email or password.");
        }
        return user;
    }

    public Optional<User> findById(long userId) {
        if (userId <= 0) {
            return Optional.empty();
        }
        return userRepository.findById(userId);
    }

    public User requireUserById(long userId) {
        return findById(userId)
                .orElseThrow(() -> AppException.unauthorized("Authenticated user session is no longer valid."));
    }
}
