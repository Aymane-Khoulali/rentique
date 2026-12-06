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

@WebServlet("/login")
public final class LoginServlet extends HttpServlet {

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
                    response.encodeRedirectURL(
                            request.getContextPath() + "/"
                    )
            );
            return;
        }

        showLogin(request, response);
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

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        AuthenticationService.AuthenticatedUser user =
                auth.authenticate(email, password);

        if (user == null) {
            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            request.setAttribute(
                    "loginError",
                    "Invalid email or password."
            );

            showLogin(request, response);
            return;
        }

        WebSessionSecurity.establishLogin(request, user);

        response.sendRedirect(
                response.encodeRedirectURL(
                        request.getContextPath() + "/"
                )
        );
    }

    private void showLogin(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        request.setAttribute(
                "csrfToken",
                WebSessionSecurity.csrfToken(request)
        );

        request.getRequestDispatcher(
                "/WEB-INF/views/auth/login.jsp"
        ).forward(request, response);
    }
}
