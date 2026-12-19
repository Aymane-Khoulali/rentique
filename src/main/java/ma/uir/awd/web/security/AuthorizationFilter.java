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
                "/customer/*",
                "/",
                "/index.jsp",
                "/vehicles",
                "/vehicle"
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

        String path = request.getServletPath();
        boolean protectedPath = path.equals("/admin") || path.startsWith("/admin/")
                || path.equals("/agent") || path.startsWith("/agent/")
                || path.equals("/customer") || path.startsWith("/customer/");
        Long userId = WebSessionSecurity.currentUserId(request);
        User.Role role = activeRole(userId);

        if (protectedPath) {
            response.setHeader("Cache-Control", "no-store");
            if (role == null) {
                if (userId != null) {
                    WebSessionSecurity.logout(request);
                }
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
            if (!allowed(path, role)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied");
                return;
            }
            request.setAttribute("authenticatedUserId", userId);
            request.setAttribute("authenticatedUserRole", role);
        }

        if (role != null) {
            response.setHeader("Cache-Control", "no-store");
            request.setAttribute("navigationRole", role.name());
            request.setAttribute("navigationCsrfToken", WebSessionSecurity.csrfToken(request));
        }
        chain.doFilter(request, response);
    }

    private static User.Role activeRole(Long userId) {
        if (userId == null) {
            return null;
        }
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            User user = session.get(User.class, userId);
            return user != null && user.isActive() ? user.getRole() : null;
        }
    }

    private static boolean allowed(String path, User.Role role) {
        if (path.startsWith("/admin/")) {
            return role == User.Role.ADMIN || (role == User.Role.AGENT
                    && (path.equals("/admin/vehicles") || path.equals("/admin/maintenance")));
        }
        if (path.startsWith("/agent/")) {
            return role == User.Role.AGENT || role == User.Role.ADMIN;
        }
        return path.startsWith("/customer/") && role == User.Role.CUSTOMER;
    }
}
