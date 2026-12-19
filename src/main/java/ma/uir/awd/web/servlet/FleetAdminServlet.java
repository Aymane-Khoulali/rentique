package ma.uir.awd.web.servlet;

import java.io.IOException;
import ma.uir.awd.metier.service.IApplicationReadMetier;
import ma.uir.awd.metier.service.impl.ApplicationReadMetierImpl;

import javax.persistence.PersistenceException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.web.security.WebSessionSecurity;


abstract class FleetAdminServlet<T> extends HttpServlet {
    private final IApplicationReadMetier reads = new ApplicationReadMetierImpl();

    private final Class<T> entityType;

    FleetAdminServlet(Class<T> entityType) {
        this.entityType = entityType;
    }

    abstract void save(HttpServletRequest request, Long id);

    abstract void setActive(Long id, boolean active);

    @Override
    protected final void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if ("new".equals(action)) {
            render(request, response, "form");
            return;
        }
        try {
            if ("edit".equals(action)) {
                T item = reads.namedItem(entityType, parseId(request));
                if (item == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                request.setAttribute("item", item);
                render(request, response, "form");
            } else {
                renderList(request, response);
            }
        } catch (IllegalArgumentException exception) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "A valid ID is required.");
        }
    }

    @Override
    protected final void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String action = request.getParameter("action");
        boolean saveAction = "create".equals(action) || "update".equals(action);
        if (!saveAction && !"activate".equals(action) && !"deactivate".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
            return;
        }

        Long id = null;
        if (!"create".equals(action)) {
            try {
                id = parseId(request);
            } catch (IllegalArgumentException exception) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "A valid ID is required.");
                return;
            }
            if (reads.namedItem(entityType, id) == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }

        String error;
        try {
            if (saveAction) {
                save(request, id);
            } else {
                setActive(id, "activate".equals(action));
            }
            response.sendRedirect(request.getContextPath() + request.getServletPath() + "?saved=1");
            return;
        } catch (IllegalArgumentException | IllegalStateException exception) {
            error = exception.getMessage();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        } catch (PersistenceException exception) {
            log("Unable to save fleet administration change", exception);
            error = "The change could not be saved. Please try again.";
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }

        request.setAttribute("error", error);
        if (saveAction) {
            request.setAttribute("submitted", true);
            request.setAttribute("editId", id);
            render(request, response, "form");
        } else {
            renderList(request, response);
        }
    }

    private static long parseId(HttpServletRequest request) {
        long id = Long.parseLong(request.getParameter("id"));
        if (id <= 0) {
            throw new IllegalArgumentException("A valid ID is required.");
        }
        return id;
    }

    private void renderList(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("items", reads.namedItems(entityType));
        render(request, response, "list");
    }

    private void render(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.setAttribute("adminRoute", request.getContextPath() + request.getServletPath());
        request.setAttribute("csrfToken", WebSessionSecurity.csrfToken(request));
        request.getRequestDispatcher("/WEB-INF/views" + request.getServletPath() + "/" + view + ".jsp")
                .forward(request, response);
    }
}
