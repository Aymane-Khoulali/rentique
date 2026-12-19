package ma.uir.awd.config;

import java.time.LocalDateTime;
import java.util.UUID;
import ma.uir.awd.entity.User;
import ma.uir.awd.metier.service.impl.HibernateAuthenticationService;
import ma.uir.awd.metier.service.impl.UserMetierImpl;
import org.hibernate.Session;

public final class HibernateUserManagementTest {
    public static void main(String[] args) {
        String suffix = UUID.randomUUID().toString();
        String adminEmail = "admin-" + suffix + "@example.invalid";
        String agentEmail = "agent-" + suffix + "@example.invalid";
        String password = "Test-only-password-123";
        String replacement = "Updated-test-password-456";

        var factory = HibernateUtil.getSessionFactory();
        var service = new UserMetierImpl();
        var auth = new HibernateAuthenticationService();
        try {
            Long actor;
            try (Session session = factory.openSession()) {
                var tx = session.beginTransaction();
                User admin = new User("Fixture admin", adminEmail, "fixture only", User.Role.ADMIN, LocalDateTime.now());
                session.persist(admin);
                actor = admin.getId();
                tx.commit();
            }
            service.save(actor, null, "Fixture agent", agentEmail, password, User.Role.AGENT);
            var account = service.list().stream().filter(u -> u.email().equals(agentEmail)).findFirst().orElseThrow();
            require(account.role() == User.Role.AGENT && auth.authenticate(agentEmail, password) != null,
                    "Created staff account must be able to sign in");
            service.save(actor, account.id(), "Renamed agent", agentEmail, replacement, User.Role.AGENT);
            require(auth.authenticate(agentEmail, password) == null
                            && auth.authenticate(agentEmail, replacement) != null, "Password update failed");
            service.setActive(actor, account.id(), false);
            require(auth.authenticate(agentEmail, replacement) == null, "Deactivated account signed in");
            service.setActive(actor, account.id(), true);
            require(auth.authenticate(agentEmail, replacement) != null, "Reactivated account cannot sign in");
            try {
                service.setActive(actor, actor, false);
                throw new AssertionError("Administrator self-deactivation permitted");
            } catch (IllegalArgumentException expected) {
                // The administrator remains active.
            }
            System.out.println("User management: creation, password update, activation and self-protection passed");
        } finally {
            try (Session session = factory.openSession()) {
                var tx = session.beginTransaction();
                session.createQuery("delete from User where email in (:admin, :agent)")
                        .setParameter("admin", adminEmail).setParameter("agent", agentEmail).executeUpdate();
                tx.commit();
            } finally {
                HibernateUtil.shutdown();
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
