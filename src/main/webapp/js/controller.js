/**
 * Client-side MVC Controller for MUToDo.
 * Coordinates user input validation, REST API requests via MuTodoApi,
 * client UI state, and view updates via MuTodoView.
 */
(function (global) {
    "use strict";

    var Api = global.MuTodoApi;
    var View = global.MuTodoView;

    var state = {
        user: null,
        allTodos: [],
        filter: "all"
    };

    function init() {
        var page = document.body.getAttribute("data-page");
        if (page === "login") {
            initLoginPage();
        } else if (page === "register") {
            initRegisterPage();
        } else if (page === "todos") {
            initTodosPage();
        }
    }

    function initLoginPage() {
        var form = document.getElementById("login-form");
        var submitBtn = document.getElementById("login-submit");

        form.addEventListener("submit", async function (event) {
            event.preventDefault();
            View.clearBanner();
            View.setFieldError("login-identifier", "login-identifier-error", "");
            View.setFieldError("login-password", "login-password-error", "");

            var identifier = document.getElementById("login-identifier").value.trim();
            var password = document.getElementById("login-password").value;

            var valid = true;
            if (!identifier) {
                View.setFieldError("login-identifier", "login-identifier-error", "Please enter your username or email.");
                valid = false;
            }
            if (!password) {
                View.setFieldError("login-password", "login-password-error", "Please enter your password.");
                valid = false;
            }
            if (!valid) {
                return;
            }

            View.setButtonLoading(submitBtn, true, "Signing in...", "Sign In");
            try {
                await Api.login({ identifier: identifier, password: password });
                global.location.assign(Api.getBasePath() + "/todos");
            } catch (err) {
                View.showBanner("error", err.message || "Unable to sign in.");
                View.setButtonLoading(submitBtn, false, "Signing in...", "Sign In");
            }
        });
    }

    function initRegisterPage() {
        var form = document.getElementById("register-form");
        var submitBtn = document.getElementById("register-submit");
        var postActions = document.getElementById("register-success-actions");

        form.addEventListener("submit", async function (event) {
            event.preventDefault();
            View.clearBanner();
            View.setFieldError("register-username", "register-username-error", "");
            View.setFieldError("register-email", "register-email-error", "");
            View.setFieldError("register-password", "register-password-error", "");
            View.setFieldError("register-confirm", "register-confirm-error", "");

            var username = document.getElementById("register-username").value.trim();
            var email = document.getElementById("register-email").value.trim();
            var password = document.getElementById("register-password").value;
            var confirmPassword = document.getElementById("register-confirm").value;

            var valid = true;
            if (!/^[a-zA-Z0-9_.-]{3,30}$/.test(username)) {
                View.setFieldError(
                    "register-username",
                    "register-username-error",
                    "Username must be 3-30 characters (letters, digits, '.', '_', '-')."
                );
                valid = false;
            }
            if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email)) {
                View.setFieldError("register-email", "register-email-error", "Please enter a valid email address.");
                valid = false;
            }
            if (password.length < 8 || password.length > 128) {
                View.setFieldError("register-password", "register-password-error", "Password must be 8-128 characters.");
                valid = false;
            }
            if (confirmPassword !== password) {
                View.setFieldError("register-confirm", "register-confirm-error", "Passwords do not match.");
                valid = false;
            }
            if (!valid) {
                return;
            }

            View.setButtonLoading(submitBtn, true, "Creating account...", "Create Account");
            try {
                var result = await Api.register({
                    username: username,
                    email: email,
                    password: password,
                    confirmPassword: confirmPassword
                });
                var createdName = result && result.user ? result.user.username : username;
                View.showBanner(
                    "success",
                    "Account created for " + createdName + ". You can now sign in with your credentials."
                );
                form.reset();
                form.classList.add("hidden");
                postActions.classList.remove("hidden");
            } catch (err) {
                View.showBanner("error", err.message || "Registration failed.");
            } finally {
                View.setButtonLoading(submitBtn, false, "Creating account...", "Create Account");
            }
        });
    }

    async function initTodosPage() {
        bindDashboardEvents();

        try {
            var me = await Api.me();
            state.user = me.user;
            var usernameEl = document.getElementById("current-username");
            if (usernameEl && state.user) {
                usernameEl.textContent = state.user.username;
            }
            await refreshTodos();
        } catch (err) {
            if (err.status === 401) {
                global.location.assign(Api.getBasePath() + "/login");
                return;
            }
            View.showBanner("error", err.message || "Failed to load dashboard.");
        }
    }

    function bindDashboardEvents() {
        var createForm = document.getElementById("create-todo-form");
        var createBtn = document.getElementById("create-todo-submit");
        var editForm = document.getElementById("edit-todo-form");
        var editSaveBtn = document.getElementById("edit-save-btn");
        var logoutBtn = document.getElementById("logout-btn");

        createForm.addEventListener("submit", async function (event) {
            event.preventDefault();
            View.clearBanner();
            View.setFieldError("todo-title", "todo-title-error", "");

            var title = document.getElementById("todo-title").value.trim();
            var description = document.getElementById("todo-description").value.trim();
            var dueDate = document.getElementById("todo-due-date").value;

            if (!title) {
                View.setFieldError("todo-title", "todo-title-error", "Title is required.");
                return;
            }

            View.setButtonLoading(createBtn, true, "Adding...", "Add Todo");
            try {
                await Api.createTodo({
                    title: title,
                    description: description,
                    dueDate: dueDate || null
                });
                createForm.reset();
                await refreshTodos();
                View.showBanner("success", "Todo added.");
            } catch (err) {
                handleApiError(err, "Unable to create todo.");
            } finally {
                View.setButtonLoading(createBtn, false, "Adding...", "Add Todo");
            }
        });

        document.querySelectorAll(".filter-tab").forEach(function (tab) {
            tab.addEventListener("click", async function () {
                state.filter = tab.getAttribute("data-filter") || "all";
                await refreshTodos();
            });
        });

        document.getElementById("edit-cancel-btn").addEventListener("click", View.closeEditModal);
        document.getElementById("edit-cancel-x").addEventListener("click", View.closeEditModal);
        document.getElementById("edit-modal").addEventListener("click", function (event) {
            if (event.target.id === "edit-modal") {
                View.closeEditModal();
            }
        });

        editForm.addEventListener("submit", async function (event) {
            event.preventDefault();
            View.setFieldError("edit-todo-title", "edit-todo-title-error", "");

            var id = document.getElementById("edit-todo-id").value;
            var title = document.getElementById("edit-todo-title").value.trim();
            var description = document.getElementById("edit-todo-description").value.trim();
            var dueDate = document.getElementById("edit-todo-due-date").value;
            var completed = document.getElementById("edit-todo-completed").checked;

            if (!title) {
                View.setFieldError("edit-todo-title", "edit-todo-title-error", "Title is required.");
                return;
            }

            View.setButtonLoading(editSaveBtn, true, "Saving...", "Save Changes");
            try {
                await Api.updateTodo(id, {
                    title: title,
                    description: description,
                    dueDate: dueDate || null,
                    completed: completed
                });
                View.closeEditModal();
                await refreshTodos();
                View.showBanner("success", "Todo updated.");
            } catch (err) {
                handleApiError(err, "Unable to update todo.");
            } finally {
                View.setButtonLoading(editSaveBtn, false, "Saving...", "Save Changes");
            }
        });

        logoutBtn.addEventListener("click", async function () {
            View.setButtonLoading(logoutBtn, true, "Logging out...", "Log Out");
            try {
                await Api.logout();
            } catch (ignored) {
                // Redirect regardless if session already expired.
            }
            global.location.assign(Api.getBasePath() + "/login");
        });
    }

    async function refreshTodos() {
        View.setDashboardLoading(true);
        try {
            var allTodos = await Api.listTodos("all");
            state.allTodos = Array.isArray(allTodos) ? allTodos : [];
            View.renderCounts(state.allTodos, state.filter);

            var visibleTodos = state.filter === "all"
                    ? state.allTodos
                    : await Api.listTodos(state.filter);

            View.renderTodos(visibleTodos, state.filter, {
                onToggleComplete: handleToggleComplete,
                onOpenEdit: View.openEditModal,
                onDelete: handleDeleteTodo
            });
        } catch (err) {
            handleApiError(err, "Failed to load todos.");
        } finally {
            View.setDashboardLoading(false);
        }
    }

    async function handleToggleComplete(todo, completed) {
        View.clearBanner();
        try {
            await Api.setTodoCompleted(todo.id, completed);
            await refreshTodos();
        } catch (err) {
            handleApiError(err, "Unable to update todo status.");
            await refreshTodos();
        }
    }

    async function handleDeleteTodo(todo) {
        View.clearBanner();
        try {
            await Api.deleteTodo(todo.id);
            await refreshTodos();
            View.showBanner("success", "Todo deleted.");
        } catch (err) {
            handleApiError(err, "Unable to delete todo.");
        }
    }

    function handleApiError(err, fallbackMessage) {
        if (err && err.status === 401) {
            global.location.assign(Api.getBasePath() + "/login");
            return;
        }
        View.showBanner("error", (err && err.message) || fallbackMessage);
    }

    document.addEventListener("DOMContentLoaded", init);
})(window);
