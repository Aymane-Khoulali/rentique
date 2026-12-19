package ma.uir.awd.web.servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.metier.service.IRevenueMetier;
import ma.uir.awd.metier.service.impl.RevenueMetierImpl;

@WebServlet("/admin/revenue")
public final class AdminRevenueServlet extends HttpServlet {

    private final IRevenueMetier revenue = new RevenueMetierImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("revenue", revenue.summarize());
        request.getRequestDispatcher("/WEB-INF/views/admin/revenue/index.jsp").forward(request, response);
    }
}
