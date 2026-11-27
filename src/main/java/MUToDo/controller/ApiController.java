package MUToDo.controller;

import MUToDo.model.Todo;
import MUToDo.model.User;
import MUToDo.service.AppException;
import MUToDo.service.TodoService;
import MUToDo.service.UserService;
import MUToDo.util.AppContextListener;
import MUToDo.util.JsonUtil;
import MUToDo.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server-side application controller exposing the REST API under /api/*.
 * Delegates domain rules to {@link UserService} and {@link TodoService}.
 */
public class ApiController extends HttpServlet {

    private static final String SESSION_USER_ID = "userId";
    private static final String SESSION_USERNAME = "username";
    private static final String SESSION_CSRF_TOKEN = "csrfToken";
    private static final String CSRF_HEADER = "X-CSRF-Token";
    private static final int MAX_REQUEST_BODY_BYTES = 64 * 1024;

    private UserService userService;
    private TodoService todoService;

    @Override
    public void init() throws ServletException {
        this.userService = (UserService) getServletContext().getAttribute(AppContextListener.ATTR_USER_SERVICE);
        this.todoService = (TodoService) getServletContext().getAttribute(AppContextListener.ATTR_TODO_SERVICE);
        if (this.userService == null || this.todoService == null) {
            throw new ServletException("Application services are not initialized in ServletContext.");
        }
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        applyApiHeaders(resp);
        String method = req.getMethod().toUpperCase();
        String path = normalizePath(req.getPathInfo());

        try {
            if (path.startsWith("/auth/")) {
                handleAuthRoute(method, path, req, resp);
            } else if ("/todos".equals(path) || path.startsWith("/todos/")) {
                handleTodoRoute(method, path, req, resp);
            } else {
                writeError(resp, 404, "API endpoint not found.");
            }
        } catch (AppException e) {
            writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (Throwable t) {
            getServletContext().log("Unhandled error in ApiController for " + method + " " + path, t);
            writeError(resp, 500, "An unexpected server error occurred.");
        }
    }

    private void handleAuthRoute(String method, String path, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        switch (path) {
            case "/auth/register":
                requireMethod(method, "POST");
                handleRegister(req, resp);
                return;
            case "/auth/login":
                requireMethod(method, "POST");
                handleLogin(req, resp);
                return;
            case "/auth/logout":
                requireMethod(method, "POST");
                handleLogout(req, resp);
                return;
            case "/auth/me":
                requireMethod(method, "GET");
                handleMe(req, resp);
                return;
            default:
                writeError(resp, 404, "Authentication endpoint not found.");
        }
    }

    private void handleTodoRoute(String method, String path, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        HttpSession session = requireAuthenticatedSession(req);
        long userId = (Long) session.getAttribute(SESSION_USER_ID);

        if (!"GET".equals(method)) {
            verifyCsrfToken(req, session);
        }

        if ("/todos".equals(path)) {
            if ("GET".equals(method)) {
                String status = req.getParameter("status");
                List<Todo> todos = todoService.listTodos(userId, status);
                writeJson(resp, 200, JsonUtil.toTodoDtoList(todos));
                return;
            }
            if ("POST".equals(method)) {
                Map<String, Object> body = readJsonObject(req);
                String title = JsonUtil.getString(body, "title");
                String description = JsonUtil.getString(body, "description");
                String dueDate = JsonUtil.getString(body, "dueDate");
                Todo created = todoService.createTodo(userId, title, description, dueDate);
                resp.setHeader("Location", req.getContextPath() + "/api/todos/" + created.getId());
                writeJson(resp, 201, JsonUtil.toTodoDto(created));
                return;
            }
            throw new AppException(405, "Method " + method + " is not allowed for /api/todos.");
        }

        String remainder = path.substring("/todos/".length());
        if (remainder.endsWith("/complete")) {
            requireMethod(method, "PATCH");
            String idPart = remainder.substring(0, remainder.length() - "/complete".length());
            long todoId = parsePositiveId(idPart);
            Map<String, Object> body = readJsonObject(req);
            Boolean completed = JsonUtil.getBoolean(body, "completed");
            if (completed == null) {
                throw AppException.badRequest("Field 'completed' (boolean) is required.");
            }
            Todo updated = todoService.setCompleted(userId, todoId, completed);
            writeJson(resp, 200, JsonUtil.toTodoDto(updated));
            return;
        }

        if (remainder.contains("/")) {
            writeError(resp, 404, "Todo endpoint not found.");
            return;
        }

        long todoId = parsePositiveId(remainder);
        switch (method) {
            case "GET":
                Todo todo = todoService.getTodo(userId, todoId);
                writeJson(resp, 200, JsonUtil.toTodoDto(todo));
                return;
            case "PUT":
                Map<String, Object> body = readJsonObject(req);
                String title = JsonUtil.getString(body, "title");
                String description = JsonUtil.getString(body, "description");
                String dueDate = JsonUtil.getString(body, "dueDate");
                Boolean completed = JsonUtil.getBoolean(body, "completed");
                Todo updated = todoService.updateTodo(userId, todoId, title, description, dueDate, completed);
                writeJson(resp, 200, JsonUtil.toTodoDto(updated));
                return;
            case "DELETE":
                todoService.deleteTodo(userId, todoId);
                resp.setStatus(204);
                return;
            default:
                throw new AppException(405, "Method " + method + " is not allowed for /api/todos/{id}.");
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> body = readJsonObject(req);
        String username = JsonUtil.getString(body, "username");
        String email = JsonUtil.getString(body, "email");
        String password = JsonUtil.getString(body, "password");
        String confirmPassword = JsonUtil.getString(body, "confirmPassword");

        User user = userService.register(username, email, password, confirmPassword);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user", JsonUtil.toUserDto(user));
        payload.put("message", "Registration successful. You can now log in.");
        writeJson(resp, 201, payload);
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> body = readJsonObject(req);
        String identifier = firstNonNullString(body, "identifier", "usernameOrEmail", "username", "email");
        String password = JsonUtil.getString(body, "password");

        User user = userService.authenticate(identifier, password);
        String csrfToken = establishAuthenticatedSession(req, user);
        resp.setHeader(CSRF_HEADER, csrfToken);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user", JsonUtil.toUserDto(user));
        payload.put("csrfToken", csrfToken);
        writeJson(resp, 200, payload);
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = requireAuthenticatedSession(req);
        verifyCsrfToken(req, session);
        session.invalidate();

        Cookie cleared = new Cookie("JSESSIONID", "");
        cleared.setMaxAge(0);
        cleared.setHttpOnly(true);
        String ctxPath = req.getContextPath();
        cleared.setPath(ctxPath == null || ctxPath.isEmpty() ? "/" : ctxPath);
        resp.addCookie(cleared);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("message", "Logged out successfully.");
        writeJson(resp, 200, payload);
    }

    private void handleMe(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = requireAuthenticatedSession(req);
        long userId = (Long) session.getAttribute(SESSION_USER_ID);
        User user = userService.requireUserById(userId);
        String csrfToken = ensureCsrfToken(session);
        resp.setHeader(CSRF_HEADER, csrfToken);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user", JsonUtil.toUserDto(user));
        payload.put("csrfToken", csrfToken);
        writeJson(resp, 200, payload);
    }

    private String establishAuthenticatedSession(HttpServletRequest req, User user) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            session = req.getSession(true);
        } else {
            req.changeSessionId();
        }
        String csrfToken = PasswordUtil.generateRandomToken();
        session.setAttribute(SESSION_USER_ID, user.getId());
        session.setAttribute(SESSION_USERNAME, user.getUsername());
        session.setAttribute(SESSION_CSRF_TOKEN, csrfToken);
        return csrfToken;
    }

    private HttpSession requireAuthenticatedSession(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            throw AppException.unauthorized("Authentication required.");
        }
        Object userIdAttr = session.getAttribute(SESSION_USER_ID);
        if (!(userIdAttr instanceof Long)) {
            throw AppException.unauthorized("Authentication required.");
        }
        return session;
    }

    private static String ensureCsrfToken(HttpSession session) {
        Object existing = session.getAttribute(SESSION_CSRF_TOKEN);
        if (existing instanceof String && !((String) existing).isEmpty()) {
            return (String) existing;
        }
        String token = PasswordUtil.generateRandomToken();
        session.setAttribute(SESSION_CSRF_TOKEN, token);
        return token;
    }

    private static void verifyCsrfToken(HttpServletRequest req, HttpSession session) {
        String expected = (String) session.getAttribute(SESSION_CSRF_TOKEN);
        String provided = req.getHeader(CSRF_HEADER);
        if (expected == null || provided == null
                || !MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8),
                        provided.getBytes(StandardCharsets.UTF_8))) {
            throw AppException.forbidden("Invalid or missing CSRF token.");
        }
    }

    private static void requireMethod(String actual, String expected) {
        if (!expected.equals(actual)) {
            throw new AppException(405, "Method " + actual + " is not allowed on this endpoint.");
        }
    }

    private static long parsePositiveId(String raw) {
        if (raw == null || raw.isEmpty()) {
            throw AppException.badRequest("Todo ID is required.");
        }
        try {
            long id = Long.parseLong(raw);
            if (id <= 0) {
                throw AppException.badRequest("Todo ID must be a positive integer.");
            }
            return id;
        } catch (NumberFormatException e) {
            throw AppException.badRequest("Invalid Todo ID: '" + raw + "'.");
        }
    }

    private static String normalizePath(String pathInfo) {
        if (pathInfo == null || pathInfo.isEmpty()) {
            return "";
        }
        if (pathInfo.length() > 1 && pathInfo.endsWith("/")) {
            return pathInfo.substring(0, pathInfo.length() - 1);
        }
        return pathInfo;
    }

    private static String firstNonNullString(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            String value = JsonUtil.getString(map, key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static Map<String, Object> readJsonObject(HttpServletRequest req) throws IOException {
        String contentType = req.getContentType();
        if (contentType != null && !contentType.toLowerCase().contains("application/json")) {
            throw new AppException(415, "Content-Type must be application/json.");
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            char[] buf = new char[2048];
            int total = 0;
            int read;
            while ((read = reader.read(buf)) != -1) {
                total += read;
                if (total > MAX_REQUEST_BODY_BYTES) {
                    throw AppException.badRequest("Request body exceeds maximum allowed size.");
                }
                sb.append(buf, 0, read);
            }
        }
        return JsonUtil.parseObject(sb.toString());
    }

    private static void applyApiHeaders(HttpServletResponse resp) {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, private");
        resp.setHeader("Pragma", "no-cache");
        resp.setHeader("X-Content-Type-Options", "nosniff");
    }

    private static void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(JsonUtil.toJson(body));
    }

    private static void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("error", message);
        writeJson(resp, status, error);
    }
}
