/**
 * View rendering helpers for MUToDo.
 * Updates DOM safely using textContent (no raw HTML interpolation of user input).
 */
(function (global) {
    "use strict";

    function showBanner(type, message) {
        var banner = document.getElementById("status-banner");
        if (!banner) {
            return;
        }
        banner.className = "alert alert-" + type;
        banner.textContent = message;
    }

    function clearBanner() {
        var banner = document.getElementById("status-banner");
        if (!banner) {
            return;
        }
        banner.className = "alert hidden";
        banner.textContent = "";
    }

    function setFieldError(inputId, errorId, message) {
        var input = document.getElementById(inputId);
        var errorEl = document.getElementById(errorId);
        if (input) {
            if (message) {
                input.classList.add("invalid");
            } else {
                input.classList.remove("invalid");
            }
        }
        if (errorEl) {
            errorEl.textContent = message || "";
        }
    }

    function setButtonLoading(button, isLoading, loadingText, defaultText) {
        if (!button) {
            return;
        }
        button.disabled = isLoading;
        button.textContent = isLoading ? loadingText : defaultText;
    }

    function setDashboardLoading(isLoading) {
        var el = document.getElementById("loading-indicator");
        if (el) {
            el.classList.toggle("hidden", !isLoading);
        }
    }

    function formatDateTime(isoString) {
        if (!isoString) {
            return "";
        }
        var date = new Date(isoString);
        if (Number.isNaN(date.getTime())) {
            return isoString;
        }
        return date.toLocaleString(undefined, {
            year: "numeric",
            month: "short",
            day: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    }

    function isOverdue(todo) {
        if (todo.completed || !todo.dueDate) {
            return false;
        }
        var now = new Date();
        var today = now.getFullYear() + "-"
                + String(now.getMonth() + 1).padStart(2, "0") + "-"
                + String(now.getDate()).padStart(2, "0");
        return todo.dueDate < today;
    }

    function renderCounts(allTodos, activeFilter) {
        var total = allTodos.length;
        var completed = allTodos.filter(function (t) { return t.completed; }).length;
        var pending = total - completed;

        var countAll = document.getElementById("count-all");
        var countPending = document.getElementById("count-pending");
        var countCompleted = document.getElementById("count-completed");
        var summary = document.getElementById("todo-summary");

        if (countAll) { countAll.textContent = String(total); }
        if (countPending) { countPending.textContent = String(pending); }
        if (countCompleted) { countCompleted.textContent = String(completed); }
        if (summary) {
            summary.textContent = total + " total · " + pending + " pending · " + completed + " completed";
        }

        document.querySelectorAll(".filter-tab").forEach(function (tab) {
            var isActive = tab.getAttribute("data-filter") === activeFilter;
            tab.classList.toggle("active", isActive);
            tab.setAttribute("aria-selected", isActive ? "true" : "false");
        });
    }

    function renderTodos(todos, activeFilter, handlers) {
        var list = document.getElementById("todo-list");
        var emptyState = document.getElementById("empty-state");
        var emptyTitle = document.getElementById("empty-state-title");
        var emptySubtitle = document.getElementById("empty-state-subtitle");

        if (!list || !emptyState) {
            return;
        }

        list.innerHTML = "";

        if (!todos || todos.length === 0) {
            emptyState.classList.remove("hidden");
            if (activeFilter === "pending") {
                emptyTitle.textContent = "No pending todos";
                emptySubtitle.textContent = "Everything is caught up, or add a new task.";
            } else if (activeFilter === "completed") {
                emptyTitle.textContent = "No completed todos yet";
                emptySubtitle.textContent = "Mark a pending task as completed to see it here.";
            } else {
                emptyTitle.textContent = "No todos yet";
                emptySubtitle.textContent = "Create your first task using the form on the left.";
            }
            return;
        }

        emptyState.classList.add("hidden");

        todos.forEach(function (todo) {
            var li = document.createElement("li");
            li.className = "todo-item" + (todo.completed ? " completed" : "");
            li.setAttribute("data-todo-id", String(todo.id));

            var main = document.createElement("div");
            main.className = "todo-main";

            var checkbox = document.createElement("input");
            checkbox.type = "checkbox";
            checkbox.className = "todo-toggle";
            checkbox.checked = !!todo.completed;
            checkbox.setAttribute("aria-label", "Toggle completion for " + todo.title);
            checkbox.addEventListener("change", function () {
                handlers.onToggleComplete(todo, checkbox.checked);
            });

            var content = document.createElement("div");
            content.className = "todo-content";

            var titleRow = document.createElement("div");
            titleRow.className = "todo-title-row";

            var title = document.createElement("h3");
            title.className = "todo-title";
            title.textContent = todo.title;

            var statusBadge = document.createElement("span");
            statusBadge.className = "badge " + (todo.completed ? "badge-completed" : "badge-pending");
            statusBadge.textContent = todo.completed ? "Completed" : "Pending";

            titleRow.appendChild(title);
            titleRow.appendChild(statusBadge);

            if (isOverdue(todo)) {
                var overdueBadge = document.createElement("span");
                overdueBadge.className = "badge badge-overdue";
                overdueBadge.textContent = "Overdue";
                titleRow.appendChild(overdueBadge);
            }

            content.appendChild(titleRow);

            if (todo.description) {
                var desc = document.createElement("p");
                desc.className = "todo-description";
                desc.textContent = todo.description;
                content.appendChild(desc);
            }

            var meta = document.createElement("div");
            meta.className = "todo-meta";

            var createdSpan = document.createElement("span");
            createdSpan.textContent = "Created: " + formatDateTime(todo.createdAt);
            meta.appendChild(createdSpan);

            if (todo.dueDate) {
                var dueSpan = document.createElement("span");
                dueSpan.textContent = "Due: " + todo.dueDate;
                meta.appendChild(dueSpan);
            }

            content.appendChild(meta);
            main.appendChild(checkbox);
            main.appendChild(content);

            var actions = document.createElement("div");
            actions.className = "todo-actions";

            var editBtn = document.createElement("button");
            editBtn.type = "button";
            editBtn.className = "btn btn-ghost btn-sm";
            editBtn.textContent = "Edit";
            editBtn.addEventListener("click", function () {
                handlers.onOpenEdit(todo);
            });

            var deleteBtn = document.createElement("button");
            deleteBtn.type = "button";
            deleteBtn.className = "btn btn-danger-ghost btn-sm";
            deleteBtn.textContent = "Delete";
            deleteBtn.addEventListener("click", function () {
                handlers.onDelete(todo);
            });

            actions.appendChild(editBtn);
            actions.appendChild(deleteBtn);

            li.appendChild(main);
            li.appendChild(actions);
            list.appendChild(li);
        });
    }

    function openEditModal(todo) {
        document.getElementById("edit-todo-id").value = String(todo.id);
        document.getElementById("edit-todo-title").value = todo.title || "";
        document.getElementById("edit-todo-description").value = todo.description || "";
        document.getElementById("edit-todo-due-date").value = todo.dueDate || "";
        document.getElementById("edit-todo-completed").checked = !!todo.completed;
        setFieldError("edit-todo-title", "edit-todo-title-error", "");
        document.getElementById("edit-modal").classList.remove("hidden");
        document.getElementById("edit-todo-title").focus();
    }

    function closeEditModal() {
        document.getElementById("edit-modal").classList.add("hidden");
    }

    global.MuTodoView = {
        showBanner: showBanner,
        clearBanner: clearBanner,
        setFieldError: setFieldError,
        setButtonLoading: setButtonLoading,
        setDashboardLoading: setDashboardLoading,
        renderCounts: renderCounts,
        renderTodos: renderTodos,
        openEditModal: openEditModal,
        closeEditModal: closeEditModal
    };
})(window);
