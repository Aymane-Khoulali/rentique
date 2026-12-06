package ma.uir.awd.web.servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.metier.service.AuthenticationService;
import ma.uir.awd.metier.service.impl.HibernateAuthenticationService;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/register")
public final class RegisterServlet extends HttpServlet {

    private final AuthenticationService auth =
            new HibernateAuthenticationService();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");

        if (WebSessionSecurity.currentUserId(request) != null) {
            response.sendRedirect(
                    request.getContextPath() + "/"
            );
            return;
        }

        showForm(request, response);
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");
        request.setCharacterEncoding("UTF-8");

        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Invalid form token"
            );
            return;
        }

        if (WebSessionSecurity.currentUserId(request) != null) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN
            );
            return;
        }

        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String confirmation =
                request.getParameter("confirmPassword");

        if (password == null
                || !password.equals(confirmation)) {

            reject(
                    request,
                    response,
                    "Passwords do not match."
            );
            return;
        }

        try {
            auth.registerCustomer(fullName, email, password);

            response.sendRedirect(
                    request.getContextPath() + "/login"
            );

        } catch (IllegalArgumentException exception) {
            log("Registration validation rejected: "
                    + exception.getMessage());
            reject(
                    request,
                    response,
                    "Check your name, email and password. "
                    + "Passwords must contain at least 12 characters."
            );

        } catch (IllegalStateException exception) {
            log("Registration state rejected: "
                    + exception.getMessage());
            reject(
                    request,
                    response,
                    "Registration could not be completed. "
                    + "The email may already be registered."
            );
        }
    }

    private void reject(
            HttpServletRequest request,
            HttpServletResponse response,
            String message
    ) throws ServletException, IOException {

        response.setStatus(
                HttpServletResponse.SC_BAD_REQUEST
        );

        request.setAttribute("registrationError", message);

        showForm(request, response);
    }

    private void showForm(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        request.setAttribute(
                "csrfToken",
                WebSessionSecurity.csrfToken(request)
        );

        request.getRequestDispatcher(
                "/WEB-INF/views/auth/register.jsp"
        ).forward(request, response);
    }
}
