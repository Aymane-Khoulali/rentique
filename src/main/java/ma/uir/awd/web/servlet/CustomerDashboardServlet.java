package ma.uir.awd.web.servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/customer/dashboard")
public final class CustomerDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");
        response.setContentType("text/html;charset=UTF-8");

        String context = request.getContextPath();
        String csrf = WebSessionSecurity.csrfToken(request);

        response.getWriter().println("""
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Customer Dashboard | Rentique</title>
                </head>
                <body>
                    <h1>Rentique Customer Dashboard</h1>
                    <p>You are signed in.</p>
                    <form method="post" action="%s/logout">
                        <input type="hidden"
                               name="_csrf"
                               value="%s">
                        <button type="submit">Sign out</button>
                    </form>
                    <p><a href="%s/">Back to homepage</a></p>
                </body>
                </html>
                """.formatted(context, csrf, context));
    }
}
