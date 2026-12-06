<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8" %>
<%@ page import="ma.uir.awd.web.security.WebSessionSecurity" %>
<%
    String csrf = WebSessionSecurity.csrfToken(request);
    String error = (String) request.getAttribute(
            "registrationError"
    );
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport"
          content="width=device-width, initial-scale=1">
    <title>Create Account | Rentique</title>

    <style>
        * {
            box-sizing: border-box;
        }

        body {
            margin: 0;
            min-height: 100vh;
            display: grid;
            place-items: center;
            background: #f4f6f8;
            font-family: system-ui, sans-serif;
            color: #192734;
        }

        .card {
            width: min(450px, calc(100% - 32px));
            padding: 36px;
            background: white;
            border: 1px solid #e4e9ee;
            border-radius: 18px;
            box-shadow: 0 12px 36px rgba(0,0,0,.06);
        }

        .brand {
            font-size: 28px;
            font-weight: 800;
            letter-spacing: -.8px;
        }

        .subtitle {
            color: #687785;
            margin: 10px 0 25px;
        }

        label {
            display: block;
            font-weight: 600;
            margin: 16px 0 8px;
        }

        input {
            width: 100%;
            padding: 13px;
            border: 1px solid #cdd6de;
            border-radius: 9px;
            font: inherit;
        }

        button {
            width: 100%;
            margin-top: 26px;
            padding: 14px;
            border: none;
            border-radius: 9px;
            background: #192734;
            color: white;
            font: inherit;
            font-weight: 700;
            cursor: pointer;
        }

        .error {
            padding: 12px;
            background: #fff1f1;
            border-radius: 9px;
            color: #a42424;
            margin-bottom: 16px;
        }

        .hint {
            font-size: 12px;
            color: #687785;
            margin-top: 6px;
        }

        .footer {
            margin-top: 22px;
            text-align: center;
            font-size: 14px;
        }

        a {
            color: #23628f;
        }
    </style>
</head>

<body>
<main class="card">

    <div class="brand">Rentique.</div>

    <p class="subtitle">
        Create your account and start exploring vehicles.
    </p>

    <% if (error != null) { %>
        <div class="error" role="alert">
            <%= error.replace("&", "&amp;")
                     .replace("<", "&lt;")
                     .replace(">", "&gt;")
                     .replace("\"", "&quot;")
                     .replace("'", "&#39;") %>
        </div>
    <% } %>

    <form method="post"
          action="<%= request.getContextPath() %>/register">

        <input type="hidden"
               name="_csrf"
               value="<%= csrf %>">

        <label for="fullName">Full name</label>
        <input id="fullName"
               name="fullName"
               type="text"
               maxlength="150"
               autocomplete="name"
               required>

        <label for="email">Email address</label>
        <input id="email"
               name="email"
               type="email"
               maxlength="254"
               autocomplete="email"
               required>

        <label for="password">Password</label>
        <input id="password"
               name="password"
               type="password"
               minlength="12"
               autocomplete="new-password"
               required>

        <div class="hint">
            Use at least 12 characters.
        </div>

        <label for="confirmPassword">
            Confirm password
        </label>
        <input id="confirmPassword"
               name="confirmPassword"
               type="password"
               minlength="12"
               autocomplete="new-password"
               required>

        <button type="submit">
            Create account
        </button>
    </form>

    <div class="footer">
        Already have an account?
        <a href="<%= request.getContextPath() %>/login">
            Sign in
        </a>
    </div>

</main>
</body>
</html>
