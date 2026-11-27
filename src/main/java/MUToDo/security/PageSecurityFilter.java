package MUToDo.security;

import MUToDo.service.UserService;
import MUToDo.util.AppContextListener;
import MUToDo.util.PasswordUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Guards JSP view routes so unauthenticated users cannot access protected dashboard views,
 * redirects the landing page appropriately, and applies view security headers.
 */
public class PageSecurityFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        applySecurityHeaders(resp);

        String contextPath = req.getContextPath();
        String path = req.getRequestURI().substring(contextPath.length());

        boolean authenticated = isAuthenticated(req);

        if ("/".equals(path) || "".equals(path) || "/index.jsp".equals(path)) {
            resp.sendRedirect(contextPath + (authenticated ? "/todos" : "/login"));
            return;
        }

        if ("/todos".equals(path)) {
            if (!authenticated) {
                resp.sendRedirect(contextPath + "/login");
                return;
            }
            ensureCsrfToken(req.getSession(false));
            chain.doFilter(request, response);
            return;
        }

        if ("/login".equals(path) || "/register".equals(path)) {
            if (authenticated) {
                resp.sendRedirect(contextPath + "/todos");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isAuthenticated(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return false;
        }
        Object userIdAttr = session.getAttribute("userId");
        if (!(userIdAttr instanceof Long)) {
            return false;
        }
        long userId = (Long) userIdAttr;
        UserService userService = (UserService) req.getServletContext()
                .getAttribute(AppContextListener.ATTR_USER_SERVICE);
        if (userService != null && !userService.findById(userId).isPresent()) {
            session.invalidate();
            return false;
        }
        return true;
    }

    private static void ensureCsrfToken(HttpSession session) {
        if (session != null && !(session.getAttribute("csrfToken") instanceof String)) {
            session.setAttribute("csrfToken", PasswordUtil.generateRandomToken());
        }
    }

    private static void applySecurityHeaders(HttpServletResponse resp) {
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, private");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");
    }
}
