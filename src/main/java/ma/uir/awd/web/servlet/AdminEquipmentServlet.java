package ma.uir.awd.web.servlet;

import java.math.BigDecimal;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.metier.service.EquipmentService;
import ma.uir.awd.metier.service.impl.EquipmentServiceImpl;

@WebServlet("/admin/equipment")
public final class AdminEquipmentServlet extends FleetAdminServlet<Equipment> {

    private final EquipmentService service = new EquipmentServiceImpl();

    public AdminEquipmentServlet() {
        super(Equipment.class);
    }

    @Override
    void save(HttpServletRequest request, Long id) {
        String name = request.getParameter("name");
        String kind = request.getParameter("kind");
        String price = request.getParameter("dailyPrice");
        BigDecimal dailyPrice = null;
        if (price != null && !price.isBlank()) {
            try {
                dailyPrice = new BigDecimal(price.trim());
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Enter a valid daily price.");
            }
        }
        if (id == null) {
            service.createEquipment(name, dailyPrice, kind);
        } else {
            service.updateEquipment(id, name, dailyPrice, kind);
        }
    }

    @Override
    void setActive(Long id, boolean active) {
        if (active) {
            service.reactivateEquipment(id);
        } else {
            service.deactivateEquipment(id);
        }
    }
}
