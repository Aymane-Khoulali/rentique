package ma.uir.awd.config;

import java.util.UUID;

import ma.uir.awd.entity.User;
import ma.uir.awd.metier.service.AuthenticationService;
import ma.uir.awd.metier.service.impl.HibernateAuthenticationService;
import ma.uir.awd.metier.service.impl.PasswordHasher;

import org.hibernate.Session;
import org.hibernate.Transaction;

public final class HibernateAuthenticationServiceTest {

    private static void require(
            boolean condition,
            String message
    ) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID().toString()
                .substring(0, 8);

        String email = "auth-" + suffix + "@example.invalid";
        String password = "RentiqueSecure2026!";

        Long customerId = null;
        int passed = 0;

        try {
            String hash1 = PasswordHasher.hash(password);
            String hash2 = PasswordHasher.hash(password);

            require(
                    hash1.startsWith("pbkdf2_sha256$")
                    && !hash1.contains(password),
                    "Password was not securely encoded"
            );
            passed++;
            System.out.println("PASS: Secure password hash format");

            require(
                    !hash1.equals(hash2),
                    "Password salts were not randomized"
            );
            passed++;
            System.out.println("PASS: Randomized password salts");

            require(
                    PasswordHasher.verify(password, hash1),
                    "Correct password verification failed"
            );
            passed++;
            System.out.println("PASS: Correct password verified");

            require(
                    !PasswordHasher.verify("WrongPassword2026!", hash1),
                    "Incorrect password accepted"
            );
            passed++;
            System.out.println("PASS: Incorrect password rejected");

            require(
                    !PasswordHasher.verify(password, "invalid")
                    && !PasswordHasher.verify(password, null),
                    "Malformed password hash accepted"
            );
            passed++;
            System.out.println("PASS: Invalid hashes rejected");

            AuthenticationService auth =
                    new HibernateAuthenticationService();

            customerId = auth.registerCustomer(
                    "  Rentique Test Customer  ",
                    "  " + email.toUpperCase() + "  ",
                    password
            );

            require(customerId != null, "Customer ID missing");
            passed++;
            System.out.println("PASS: Customer registered");

            try (Session session =
                    HibernateUtil.getSessionFactory().openSession()) {

                User user = session.get(User.class, customerId);

                require(
                        user != null
                        && user.getRole() == User.Role.CUSTOMER
                        && user.isActive(),
                        "Customer role or status incorrect"
                );
                passed++;
                System.out.println(
                        "PASS: CUSTOMER role and active status"
                );

                require(
                        user.getEmail().equals(email)
                        && user.getFullName().equals(
                                "Rentique Test Customer"
                        ),
                        "Customer details were not normalized"
                );
                passed++;
                System.out.println(
                        "PASS: Email and full name normalized"
                );

                require(
                        !user.getPasswordHash().equals(password)
                        && PasswordHasher.verify(
                                password,
                                user.getPasswordHash()
                        ),
                        "Stored password was not hashed"
                );
                passed++;
                System.out.println("PASS: Password stored as hash");
            }

            AuthenticationService.AuthenticatedUser login =
                    auth.authenticate(email, password);

            require(
                    login != null
                    && login.id().equals(customerId)
                    && login.role() == User.Role.CUSTOMER,
                    "Valid login failed"
            );
            passed++;
            System.out.println("PASS: Customer login successful");

            require(
                    auth.authenticate(email, "WrongPassword2026!")
                            == null,
                    "Wrong password allowed login"
            );
            passed++;
            System.out.println("PASS: Wrong login rejected");

            boolean duplicateRejected = false;

            try {
                auth.registerCustomer(
                        "Duplicate",
                        email,
                        "AnotherSecure2026!"
                );
            } catch (IllegalStateException expected) {
                duplicateRejected = true;
            }

            require(
                    duplicateRejected,
                    "Duplicate email accepted"
            );
            passed++;
            System.out.println("PASS: Duplicate email rejected");

            boolean weakRejected = false;

            try {
                auth.registerCustomer(
                        "Weak Password",
                        "weak-" + suffix + "@example.invalid",
                        "short"
                );
            } catch (IllegalArgumentException expected) {
                weakRejected = true;
            }

            require(
                    weakRejected,
                    "Weak password accepted"
            );
            passed++;
            System.out.println("PASS: Short password rejected");

            try (Session session =
                    HibernateUtil.getSessionFactory().openSession()) {

                Transaction tx = session.beginTransaction();

                try {
                    User user = session.get(
                            User.class,
                            customerId
                    );

                    user.setActive(false);
                    tx.commit();

                } catch (RuntimeException e) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    throw e;
                }
            }

            require(
                    auth.authenticate(email, password) == null,
                    "Disabled user was allowed to log in"
            );
            passed++;
            System.out.println(
                    "PASS: Disabled customer login rejected"
            );

            require(
                    passed == 14,
                    "Expected 14 checks, got " + passed
            );

        } finally {
            try {
                if (customerId != null) {
                    try (Session session =
                            HibernateUtil.getSessionFactory()
                                    .openSession()) {

                        Transaction tx = session.beginTransaction();

                        try {
                            User user = session.get(
                                    User.class,
                                    customerId
                            );

                            if (user != null) {
                                session.delete(user);
                            }

                            tx.commit();

                        } catch (RuntimeException e) {
                            if (tx.isActive()) {
                                tx.rollback();
                            }
                            throw e;
                        }
                    }
                }
            } finally {
                HibernateUtil.shutdown();
            }
        }

        System.out.println(
                "Hibernate Authentication: "
                + passed + " passed, 0 failed"
        );
    }
}
