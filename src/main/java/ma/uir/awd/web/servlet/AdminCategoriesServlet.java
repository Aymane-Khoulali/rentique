package ma.uir.awd.web.servlet;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;

import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.VehicleCategoryService;
import ma.uir.awd.metier.service.impl.VehicleCategoryServiceImpl;

@WebServlet("/admin/categories")
public final class AdminCategoriesServlet extends FleetAdminServlet<VehicleCategory> {

    private final VehicleCategoryService service = new VehicleCategoryServiceImpl();

    public AdminCategoriesServlet() {
        super(VehicleCategory.class);
    }

    @Override
    void save(HttpServletRequest request, Long id) {
        String name = request.getParameter("name");
        String description = request.getParameter("description");
        if (id == null) {
            service.createCategory(name, description);
        } else {
            service.updateCategory(id, name, description);
        }
    }

    @Override
    void setActive(Long id, boolean active) {
        if (active) {
            service.reactivateCategory(id);
        } else {
            service.deactivateCategory(id);
        }
    }
}
