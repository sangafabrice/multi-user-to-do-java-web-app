<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="app-base" content="${pageContext.request.contextPath}">
    <title>Create Account — MUToDo</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body data-page="register">
    <main class="auth-shell">
        <section class="auth-card" aria-labelledby="register-heading">
            <div class="brand-header">
                <div class="brand-mark" aria-hidden="true">&#10003;</div>
                <div>
                    <h1 id="register-heading">Create Account</h1>
                    <p class="subtitle">Join MUToDo to organize your work</p>
                </div>
            </div>

            <div id="status-banner" class="alert hidden" role="alert" aria-live="polite"></div>

            <form id="register-form" class="stack-form" novalidate>
                <div class="form-field">
                    <label for="register-username">Username</label>
                    <input
                        type="text"
                        id="register-username"
                        name="username"
                        autocomplete="username"
                        placeholder="3-30 characters (letters, digits, . _ -)"
                        required>
                    <span class="field-error" id="register-username-error"></span>
                </div>

                <div class="form-field">
                    <label for="register-email">Email Address</label>
                    <input
                        type="email"
                        id="register-email"
                        name="email"
                        autocomplete="email"
                        placeholder="you@example.com"
                        required>
                    <span class="field-error" id="register-email-error"></span>
                </div>

                <div class="form-field">
                    <label for="register-password">Password</label>
                    <input
                        type="password"
                        id="register-password"
                        name="password"
                        autocomplete="new-password"
                        placeholder="At least 8 characters"
                        required>
                    <span class="field-error" id="register-password-error"></span>
                </div>

                <div class="form-field">
                    <label for="register-confirm">Confirm Password</label>
                    <input
                        type="password"
                        id="register-confirm"
                        name="confirmPassword"
                        autocomplete="new-password"
                        placeholder="Re-enter your password"
                        required>
                    <span class="field-error" id="register-confirm-error"></span>
                </div>

                <button type="submit" id="register-submit" class="btn btn-primary btn-block">
                    Create Account
                </button>
            </form>

            <div id="register-success-actions" class="post-register-actions hidden">
                <a href="${pageContext.request.contextPath}/login" class="btn btn-primary btn-block">
                    Proceed to Sign In
                </a>
            </div>

            <p class="auth-footer">
                Already have an account?
                <a href="${pageContext.request.contextPath}/login">Sign in</a>
            </p>
        </section>
    </main>

    <script src="${pageContext.request.contextPath}/js/api.js"></script>
    <script src="${pageContext.request.contextPath}/js/view.js"></script>
    <script src="${pageContext.request.contextPath}/js/controller.js"></script>
</body>
</html>
