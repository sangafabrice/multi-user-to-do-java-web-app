/**
 * REST API client module for MUToDo.
 * Communicates exclusively with the server-side REST controller under <contextPath>/api/.
 */
(function (global) {
    "use strict";

    function getBasePath() {
        var meta = document.querySelector('meta[name="app-base"]');
        var base = meta ? meta.getAttribute("content") : "";
        return base ? base.replace(/\/+$/, "") : "";
    }

    function getCsrfToken() {
        var meta = document.querySelector('meta[name="csrf-token"]');
        return meta ? meta.getAttribute("content") : "";
    }

    function setCsrfToken(token) {
        if (!token) {
            return;
        }
        var meta = document.querySelector('meta[name="csrf-token"]');
        if (!meta) {
            meta = document.createElement("meta");
            meta.setAttribute("name", "csrf-token");
            document.head.appendChild(meta);
        }
        meta.setAttribute("content", token);
    }

    async function request(method, path, body) {
        var headers = {
            "Accept": "application/json"
        };
        if (body !== undefined) {
            headers["Content-Type"] = "application/json";
        }
        if (method !== "GET" && method !== "HEAD") {
            var csrf = getCsrfToken();
            if (csrf) {
                headers["X-CSRF-Token"] = csrf;
            }
        }

        var response = await fetch(getBasePath() + "/api" + path, {
            method: method,
            credentials: "same-origin",
            headers: headers,
            body: body !== undefined ? JSON.stringify(body) : undefined
        });

        var headerToken = response.headers.get("X-CSRF-Token");
        if (headerToken) {
            setCsrfToken(headerToken);
        }

        if (response.status === 204) {
            return null;
        }

        var data = null;
        var text = await response.text();
        if (text) {
            try {
                data = JSON.parse(text);
            } catch (e) {
                data = { error: "Invalid server response." };
            }
        }

        if (data && data.csrfToken) {
            setCsrfToken(data.csrfToken);
        }

        if (!response.ok) {
            var err = new Error((data && data.error) || ("Request failed with status " + response.status));
            err.status = response.status;
            throw err;
        }

        return data;
    }

    global.MuTodoApi = {
        getBasePath: getBasePath,
        register: function (payload) {
            return request("POST", "/auth/register", payload);
        },
        login: function (payload) {
            return request("POST", "/auth/login", payload);
        },
        logout: function () {
            return request("POST", "/auth/logout");
        },
        me: function () {
            return request("GET", "/auth/me");
        },
        listTodos: function (status) {
            var query = status && status !== "all" ? "?status=" + encodeURIComponent(status) : "";
            return request("GET", "/todos" + query);
        },
        createTodo: function (payload) {
            return request("POST", "/todos", payload);
        },
        updateTodo: function (id, payload) {
            return request("PUT", "/todos/" + encodeURIComponent(id), payload);
        },
        setTodoCompleted: function (id, completed) {
            return request("PATCH", "/todos/" + encodeURIComponent(id) + "/complete", { completed: !!completed });
        },
        deleteTodo: function (id) {
            return request("DELETE", "/todos/" + encodeURIComponent(id));
        }
    };
})(window);
