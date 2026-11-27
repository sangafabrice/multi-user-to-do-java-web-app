package MUToDo.util;

import MUToDo.service.AppException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Input validation helpers shared across server-side domain services and API parsing.
 */
public final class ValidationUtil {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_.-]{3,30}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 128;

    private ValidationUtil() {
    }

    public static String requireValidUsername(String username) {
        String trimmed = trimToNull(username);
        if (trimmed == null || !USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw AppException.badRequest(
                    "Username must be 3-30 characters and contain only letters, digits, '.', '_' or '-'.");
        }
        return trimmed;
    }

    public static String requireValidEmail(String email) {
        String trimmed = trimToNull(email);
        if (trimmed == null || trimmed.length() > 254 || !EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw AppException.badRequest("Please provide a valid email address.");
        }
        return trimmed.toLowerCase();
    }

    public static String requireValidPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw AppException.badRequest("Password must be between 8 and 128 characters.");
        }
        return password;
    }

    public static String requireNonEmptyTitle(String title) {
        String trimmed = trimToNull(title);
        if (trimmed == null) {
            throw AppException.badRequest("Todo title is required and cannot be blank.");
        }
        if (trimmed.length() > MAX_TITLE_LENGTH) {
            throw AppException.badRequest("Todo title must not exceed " + MAX_TITLE_LENGTH + " characters.");
        }
        return trimmed;
    }

    public static String normalizeDescription(String description) {
        if (description == null) {
            return "";
        }
        String trimmed = description.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw AppException.badRequest("Todo description must not exceed " + MAX_DESCRIPTION_LENGTH + " characters.");
        }
        return trimmed;
    }

    public static LocalDate parseOptionalDueDate(String dueDateStr) {
        String trimmed = trimToNull(dueDateStr);
        if (trimmed == null) {
            return null;
        }
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw AppException.badRequest("Due date must be a valid date in YYYY-MM-DD format.");
        }
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
