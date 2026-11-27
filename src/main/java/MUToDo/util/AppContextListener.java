package MUToDo.util;

import MUToDo.repository.DatabaseManager;
import MUToDo.repository.JdbcTodoRepository;
import MUToDo.repository.JdbcUserRepository;
import MUToDo.repository.TodoRepository;
import MUToDo.repository.UserRepository;
import MUToDo.service.TodoService;
import MUToDo.service.UserService;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Initializes application persistence and domain services when the web application starts
 * and shuts down the embedded database cleanly when stopped.
 */
public class AppContextListener implements ServletContextListener {

    public static final String ATTR_DB_MANAGER = "MUToDo.dbManager";
    public static final String ATTR_USER_SERVICE = "MUToDo.userService";
    public static final String ATTR_TODO_SERVICE = "MUToDo.todoService";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        DatabaseManager dbManager = new DatabaseManager();
        UserRepository userRepo = new JdbcUserRepository(dbManager);
        TodoRepository todoRepo = new JdbcTodoRepository(dbManager);

        UserService userService = new UserService(userRepo);
        TodoService todoService = new TodoService(todoRepo, userRepo);

        ctx.setAttribute(ATTR_DB_MANAGER, dbManager);
        ctx.setAttribute(ATTR_USER_SERVICE, userService);
        ctx.setAttribute(ATTR_TODO_SERVICE, todoService);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Object attr = sce.getServletContext().getAttribute(ATTR_DB_MANAGER);
        if (attr instanceof DatabaseManager) {
            ((DatabaseManager) attr).shutdown();
        }
    }
}
