package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Vehicle;

@WebServlet("/vehicles")
public final class VehicleCatalogueServlet extends HttpServlet {

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            List<Vehicle> vehicles = session.createQuery(
                    "SELECT v FROM Vehicle v " +
                    "JOIN FETCH v.category c " +
                    "WHERE v.active = true " +
                    "AND c.active = true " +
                    "ORDER BY v.brand, v.model, v.id",
                    Vehicle.class
            ).getResultList();

            request.setAttribute("vehicles", vehicles);
            request.setAttribute("catalogueCategories", vehicles.stream()
                    .map(vehicle -> vehicle.getCategory().getName()).distinct().toList());

            request.getRequestDispatcher(
                    "/WEB-INF/views/catalogue/vehicles.jsp"
            ).forward(request, response);
        }
    }
}
