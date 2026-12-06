package ma.uir.awd.web.security;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.User;

import org.hibernate.Session;

@WebFilter(
        urlPatterns = {
                "/admin/*",
                "/agent/*",
                "/customer/*"
        }
)
public final class AuthorizationFilter implements Filter {

    @Override
    public void doFilter(
            ServletRequest servletRequest,
            ServletResponse servletResponse,
            FilterChain chain
    ) throws IOException, ServletException {

        HttpServletRequest request =
                (HttpServletRequest) servletRequest;

        HttpServletResponse response =
                (HttpServletResponse) servletResponse;

        response.setHeader("Cache-Control", "no-store");

        Long userId = WebSessionSecurity.currentUserId(request);

        if (userId == null) {
            response.sendRedirect(
                    request.getContextPath() + "/login"
            );
            return;
        }

        User.Role role;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            User user = session.get(User.class, userId);

            if (user == null || !user.isActive()) {
                WebSessionSecurity.logout(request);

                response.sendRedirect(
                        request.getContextPath() + "/login"
                );
                return;
            }

            role = user.getRole();
        }

        String path = request.getServletPath();

        boolean allowed;

        if (path.startsWith("/admin/")) {
            allowed = role == User.Role.ADMIN;

        } else if (path.startsWith("/agent/")) {
            allowed = role == User.Role.AGENT
                    || role == User.Role.ADMIN;

        } else if (path.startsWith("/customer/")) {
            allowed = role == User.Role.CUSTOMER;

        } else {
            allowed = false;
        }

        if (!allowed) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Access denied"
            );
            return;
        }

        request.setAttribute("authenticatedUserId", userId);
        request.setAttribute("authenticatedUserRole", role);

        chain.doFilter(request, response);
    }
}
