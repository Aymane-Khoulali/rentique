<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport"
          content="width=device-width, initial-scale=1">
    <title>Sign In | Rentique</title>
    <style>
        * { box-sizing: border-box; }

        body {
            margin: 0;
            min-height: 100vh;
            display: grid;
            place-items: center;
            background: #f4f6f8;
            font-family: system-ui, sans-serif;
            color: #192734;
        }

        .login-card {
            width: min(420px, calc(100% - 32px));
            padding: 36px;
            background: #fff;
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
            margin: 10px 0 28px;
        }

        label {
            display: block;
            font-weight: 600;
            margin: 18px 0 8px;
        }

        input {
            width: 100%;
            padding: 13px;
            border: 1px solid #cdd6de;
            border-radius: 9px;
            font: inherit;
        }

        input:focus {
            outline: 2px solid #537fa3;
            outline-offset: 1px;
        }

        button {
            width: 100%;
            margin-top: 26px;
            padding: 14px;
            border: 0;
            border-radius: 9px;
            background: #192734;
            color: white;
            font: inherit;
            font-weight: 700;
            cursor: pointer;
        }

        .error {
            background: #fff1f1;
            color: #a42424;
            padding: 12px;
            border-radius: 9px;
            margin-bottom: 15px;
        }

        .footer {
            margin-top: 22px;
            text-align: center;
            font-size: 14px;
        }

        a { color: #23628f; }
    </style>
</head>
<body>
    <main class="login-card">
        <div class="brand">Rentique.</div>
        <p class="subtitle">
            Welcome back. Sign in to your account.
        </p>

        <c:if test="${not empty requestScope.loginError}">
            <div class="error" role="alert">
                <c:out value="${requestScope.loginError}"/>
            </div>
        </c:if>

        <form method="post"
              action="${pageContext.request.contextPath}/login">

            <input type="hidden"
                   name="_csrf"
                   value="<c:out value='${requestScope.csrfToken}'/>">

            <label for="email">Email address</label>
            <input id="email"
                   name="email"
                   type="email"
                   autocomplete="username"
                   maxlength="254"
                   required>

            <label for="password">Password</label>
            <input id="password"
                   name="password"
                   type="password"
                   autocomplete="current-password"
                   required>

            <button type="submit">Sign in</button>
        </form>

        <div class="footer">
            New to Rentique?
            <a href="${pageContext.request.contextPath}/register">
                Create an account
            </a>
        </div>
    </main>
</body>
</html>
