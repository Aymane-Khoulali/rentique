package ma.uir.awd.web.servlet;

import java.io.IOException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import ma.uir.awd.metier.service.IAgencySettingsMetier;
import ma.uir.awd.metier.service.IApplicationReadMetier;
import ma.uir.awd.metier.service.impl.AgencySettingsMetierImpl;
import ma.uir.awd.metier.service.impl.ApplicationReadMetierImpl;

/** Public catalogue facts only. Questions and conversation history stay in the browser. */
@WebServlet("/rental-help")
public final class RentalHelpServlet extends HttpServlet {
    private final IApplicationReadMetier reads;
    private final IAgencySettingsMetier billing;

    public RentalHelpServlet() {
        this(new ApplicationReadMetierImpl(), new AgencySettingsMetierImpl());
    }

    RentalHelpServlet(IApplicationReadMetier reads, IAgencySettingsMetier billing) {
        this.reads = reads;
        this.billing = billing;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setContentType("text/plain;charset=UTF-8");
        var out = response.getWriter();
        if ("billing".equals(request.getParameter("topic"))) {
            var settings = billing.findCurrent();
            if (settings != null) {
                out.println(settings.getVatRate() + "\t" + settings.getLateFeePerDay());
            }
        } else {
            for (var car : reads.catalogue()) {
                String name = (car.getBrand() + " " + car.getModel()).replaceAll("\\s+", " ");
                out.println(name + "\t" + car.getDailyRate() + "\t" + car.getId());
            }
        }
    }
}
