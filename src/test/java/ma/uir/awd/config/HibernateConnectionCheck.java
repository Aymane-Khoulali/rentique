package ma.uir.awd.config;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

public class HibernateConnectionCheck {

    public static void main(String[] args) {
        try {
            SessionFactory factory = HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Object result = session
                        .createNativeQuery("SELECT DATABASE()")
                        .getSingleResult();

                System.out.println(
                        "SUCCESS: Hibernate connected to database " + result
                );
            }
        } finally {
            HibernateUtil.shutdown();
        }
    }
}
