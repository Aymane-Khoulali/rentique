package ma.uir.awd.config;

import java.util.Map;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

import ma.uir.awd.entity.AgencySettings;
import ma.uir.awd.entity.DemandForecast;
import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.ForecastModel;
import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.MaintenanceCorrection;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.ReservationEquipment;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

public final class HibernateUtil {

    private static SessionFactory sessionFactory;

    private HibernateUtil() {
    }

    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            Map<String, String> db = DatabaseConfig.load();

            Configuration configuration = new Configuration();

            configuration.setProperty(
                    "hibernate.connection.driver_class",
                    "com.mysql.cj.jdbc.Driver"
            );

            configuration.setProperty(
                    "hibernate.connection.url",
                    DatabaseConfig.jdbcUrl()
            );

            configuration.setProperty(
                    "hibernate.connection.username",
                    db.get("DB_USER")
            );

            configuration.setProperty(
                    "hibernate.connection.password",
                    db.get("DB_PASSWORD")
            );

            configuration.setProperty(
                    "hibernate.dialect",
                    "org.hibernate.dialect.MySQL8Dialect"
            );

            configuration.setProperty(
                    "hibernate.hbm2ddl.auto",
                    "validate"
            );

            configuration.setProperty(
                    "hibernate.show_sql",
                    "false"
            );

            configuration.addAnnotatedClass(VehicleCategory.class);
            configuration.addAnnotatedClass(Vehicle.class);
            configuration.addAnnotatedClass(Equipment.class);
            configuration.addAnnotatedClass(Maintenance.class);
            configuration.addAnnotatedClass(User.class);
            configuration.addAnnotatedClass(AgencySettings.class);
            configuration.addAnnotatedClass(Reservation.class);
            configuration.addAnnotatedClass(ReservationEquipment.class);
            configuration.addAnnotatedClass(Rental.class);
            configuration.addAnnotatedClass(Invoice.class);
            configuration.addAnnotatedClass(MaintenanceCorrection.class);
            configuration.addAnnotatedClass(ForecastModel.class);
            configuration.addAnnotatedClass(DemandForecast.class);

            sessionFactory = configuration.buildSessionFactory();
        }

        return sessionFactory;
    }

    public static synchronized void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
