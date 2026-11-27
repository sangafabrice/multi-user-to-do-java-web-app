<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="app-base" content="${pageContext.request.contextPath}">
    <title>Sign In — MUToDo</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body data-page="login">
    <main class="auth-shell">
        <section class="auth-card" aria-labelledby="login-heading">
            <div class="brand-header">
                <div class="brand-mark" aria-hidden="true">&#10003;</div>
                <div>
                    <h1 id="login-heading">MUToDo</h1>
                    <p class="subtitle">Sign in to manage your personal tasks</p>
                </div>
            </div>

            <div id="status-banner" class="alert hidden" role="alert" aria-live="polite"></div>

            <form id="login-form" class="stack-form" novalidate>
                <div class="form-field">
                    <label for="login-identifier">Username or Email</label>
                    <input
                        type="text"
                        id="login-identifier"
                        name="identifier"
                        autocomplete="username"
                        placeholder="e.g. alice or alice@example.com"
                        required>
                    <span class="field-error" id="login-identifier-error"></span>
                </div>

                <div class="form-field">
                    <label for="login-password">Password</label>
                    <input
                        type="password"
                        id="login-password"
                        name="password"
                        autocomplete="current-password"
                        placeholder="Enter your password"
                        required>
                    <span class="field-error" id="login-password-error"></span>
                </div>

                <button type="submit" id="login-submit" class="btn btn-primary btn-block">
                    Sign In
                </button>
            </form>

            <p class="auth-footer">
                Don't have an account?
                <a href="${pageContext.request.contextPath}/register">Create one</a>
            </p>
        </section>
    </main>

    <script src="${pageContext.request.contextPath}/js/api.js"></script>
    <script src="${pageContext.request.contextPath}/js/view.js"></script>
    <script src="${pageContext.request.contextPath}/js/controller.js"></script>
</body>
</html>
