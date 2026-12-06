package ma.uir.awd.web.servlet;

import java.io.IOException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/logout")
public final class LogoutServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        response.setHeader("Cache-Control", "no-store");

        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Invalid form token"
            );
            return;
        }

        WebSessionSecurity.logout(request);

        response.sendRedirect(
                request.getContextPath() + "/login"
        );
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        response.setHeader("Allow", "POST");

        response.sendError(
                HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                "Logout requires POST"
        );
    }
}
