package ma.uir.awd.web.servlet;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import ma.uir.awd.entity.AgencySettings;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.metier.service.IAgencySettingsMetier;
import ma.uir.awd.metier.service.IApplicationReadMetier;

public final class RentalHelpServletTest {
    private static <T> T stub(Class<T> type, String method, Object result) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, call, args) -> call.getName().equals(method) ? result : null));
    }

    private static void check(RentalHelpServlet servlet, String topic, String expected) throws Exception {
        var text = new StringWriter();
        servlet.doGet(stub(HttpServletRequest.class, "getParameter", topic),
                stub(HttpServletResponse.class, "getWriter", new PrintWriter(text)));
        if (!text.toString().strip().equals(expected)) throw new AssertionError(text.toString());
    }

    public static void main(String[] args) throws Exception {
        var constructor = Vehicle.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        Vehicle car = constructor.newInstance();
        var id = Vehicle.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(car, 8L);
        car.setBrand("Dacia");
        car.setModel("\tDuster");
        car.setDailyRate(new BigDecimal("450.00"));
        var settings = new AgencySettings(new BigDecimal("20.00"), new BigDecimal("100.00"), "MAD");
        var servlet = new RentalHelpServlet(stub(IApplicationReadMetier.class, "catalogue", List.of(car)),
                stub(IAgencySettingsMetier.class, "findCurrent", settings));
        check(servlet, "fleet", "Dacia Duster\t450.00\t8");
        check(servlet, "billing", "20.00\t100.00");
        System.out.println("Public catalogue and billing responses passed");
    }
}
