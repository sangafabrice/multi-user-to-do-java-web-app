<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="app-base" content="${pageContext.request.contextPath}">
    <meta name="csrf-token" content="${sessionScope.csrfToken}">
    <title>My Todos — MUToDo</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body data-page="todos">
    <div class="app-shell">
        <header class="topbar">
            <div class="topbar-brand">
                <span class="brand-mark small" aria-hidden="true">&#10003;</span>
                <span class="brand-name">MUToDo</span>
            </div>
            <div class="topbar-user">
                <span class="user-pill">
                    Signed in as <strong id="current-username">...</strong>
                </span>
                <button type="button" id="logout-btn" class="btn btn-ghost">Log Out</button>
            </div>
        </header>

        <main class="dashboard-grid">
            <section class="card create-card" aria-labelledby="add-todo-heading">
                <h2 id="add-todo-heading">Add New Todo</h2>
                <form id="create-todo-form" class="stack-form" novalidate>
                    <div class="form-field">
                        <label for="todo-title">Title <span aria-hidden="true">*</span></label>
                        <input
                            type="text"
                            id="todo-title"
                            name="title"
                            maxlength="200"
                            placeholder="What needs to get done?"
                            required>
                        <span class="field-error" id="todo-title-error"></span>
                    </div>

                    <div class="form-field">
                        <label for="todo-description">Description</label>
                        <textarea
                            id="todo-description"
                            name="description"
                            rows="3"
                            maxlength="2000"
                            placeholder="Optional notes or details"></textarea>
                    </div>

                    <div class="form-field">
                        <label for="todo-due-date">Due Date (Optional)</label>
                        <input type="date" id="todo-due-date" name="dueDate">
                    </div>

                    <button type="submit" id="create-todo-submit" class="btn btn-primary btn-block">
                        Add Todo
                    </button>
                </form>
            </section>

            <section class="card list-card" aria-labelledby="todo-list-heading">
                <div class="list-header">
                    <div>
                        <h2 id="todo-list-heading">Your Todos</h2>
                        <p id="todo-summary" class="summary-text">Loading your tasks...</p>
                    </div>

                    <div class="filter-tabs" role="tablist" aria-label="Filter todos by status">
                        <button type="button" class="filter-tab active" data-filter="all" role="tab" aria-selected="true">
                            All <span class="count-badge" id="count-all">0</span>
                        </button>
                        <button type="button" class="filter-tab" data-filter="pending" role="tab" aria-selected="false">
                            Pending <span class="count-badge" id="count-pending">0</span>
                        </button>
                        <button type="button" class="filter-tab" data-filter="completed" role="tab" aria-selected="false">
                            Completed <span class="count-badge" id="count-completed">0</span>
                        </button>
                    </div>
                </div>

                <div id="status-banner" class="alert hidden" role="alert" aria-live="polite"></div>

                <div id="loading-indicator" class="loading-row hidden">Loading todos...</div>

                <ul id="todo-list" class="todo-list" aria-live="polite"></ul>

                <div id="empty-state" class="empty-state hidden">
                    <p class="empty-title" id="empty-state-title">No todos yet</p>
                    <p class="empty-subtitle" id="empty-state-subtitle">
                        Create your first task using the form on the left.
                    </p>
                </div>
            </section>
        </main>
    </div>

    <div id="edit-modal" class="modal-backdrop hidden" role="dialog" aria-modal="true" aria-labelledby="edit-modal-heading">
        <div class="modal-card">
            <div class="modal-header">
                <h2 id="edit-modal-heading">Edit Todo</h2>
                <button type="button" id="edit-cancel-x" class="icon-close" aria-label="Close modal">&times;</button>
            </div>
            <form id="edit-todo-form" class="stack-form" novalidate>
                <input type="hidden" id="edit-todo-id">

                <div class="form-field">
                    <label for="edit-todo-title">Title <span aria-hidden="true">*</span></label>
                    <input type="text" id="edit-todo-title" maxlength="200" required>
                    <span class="field-error" id="edit-todo-title-error"></span>
                </div>

                <div class="form-field">
                    <label for="edit-todo-description">Description</label>
                    <textarea id="edit-todo-description" rows="3" maxlength="2000"></textarea>
                </div>

                <div class="form-field">
                    <label for="edit-todo-due-date">Due Date</label>
                    <input type="date" id="edit-todo-due-date">
                </div>

                <label class="checkbox-row">
                    <input type="checkbox" id="edit-todo-completed">
                    <span>Mark as completed</span>
                </label>

                <div class="modal-actions">
                    <button type="button" id="edit-cancel-btn" class="btn btn-ghost">Cancel</button>
                    <button type="submit" id="edit-save-btn" class="btn btn-primary">Save Changes</button>
                </div>
            </form>
        </div>
    </div>

    <script src="${pageContext.request.contextPath}/js/api.js"></script>
    <script src="${pageContext.request.contextPath}/js/view.js"></script>
    <script src="${pageContext.request.contextPath}/js/controller.js"></script>
</body>
</html>
