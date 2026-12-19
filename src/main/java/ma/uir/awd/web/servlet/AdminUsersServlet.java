package ma.uir.awd.web.servlet;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import ma.uir.awd.entity.User;
import ma.uir.awd.metier.service.IUserMetier;
import ma.uir.awd.metier.service.impl.UserMetierImpl;
import ma.uir.awd.web.security.WebSessionSecurity;
import org.hibernate.exception.ConstraintViolationException;

@WebServlet("/admin/users")
public final class AdminUsersServlet extends HttpServlet {
    private final IUserMetier users = new UserMetierImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var accounts = users.list();
        request.setAttribute("accounts", accounts);
        request.setAttribute("roles", User.Role.values());
        request.setAttribute("csrf", WebSessionSecurity.csrfToken(request));
        String edit = request.getParameter("edit");
        if (edit != null) {
            var account = accounts.stream().filter(u -> u.id().toString().equals(edit)).findFirst();
            if (account.isEmpty()) {
                response.sendError(404);
                return;
            }
            request.setAttribute("editing", account.get());
        }
        request.getRequestDispatcher("/WEB-INF/views/admin/users/index.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(403);
            return;
        }
        try {
            Long actor = WebSessionSecurity.currentUserId(request);
            String action = request.getParameter("action");
            Long id = "create".equals(action) ? null : Long.valueOf(request.getParameter("id"));
            if ("create".equals(action) || "update".equals(action)) {
                users.save(actor, id, request.getParameter("name"), request.getParameter("email"),
                        request.getParameter("password"), User.Role.valueOf(request.getParameter("role")));
            } else if ("activate".equals(action) || "deactivate".equals(action)) {
                users.setActive(actor, id, "activate".equals(action));
            } else {
                throw new IllegalArgumentException("Unknown operation.");
            }
            response.sendRedirect(request.getContextPath() + "/admin/users?saved=1");
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException e) {
            response.setStatus(400);
            request.setAttribute("error", "Unable to save account. Check the details, email and administrator role.");
            doGet(request, response);
        } catch (ConstraintViolationException e) {
            response.setStatus(409);
            request.setAttribute("error", "Email already registered or account conflicts with existing records.");
            doGet(request, response);
        }
    }
}
