package ma.uir.awd.metier.service.impl;

import java.time.LocalDateTime;
import java.util.Locale;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.User;
import ma.uir.awd.metier.service.AuthenticationService;

import org.hibernate.Session;
import org.hibernate.Transaction;

public final class HibernateAuthenticationService
        implements AuthenticationService {

    @Override
    public Long registerCustomer(
            String fullName,
            String email,
            String password
    ) {
        if (fullName == null
                || fullName.isBlank()
                || fullName.length() > 150) {
            throw new IllegalArgumentException(
                    "Valid full name is required"
            );
        }

        String normalizedEmail = normalizeEmail(email);

        if (normalizedEmail == null) {
            throw new IllegalArgumentException(
                    "Valid email is required"
            );
        }

        // Hash before opening the database transaction.
        String passwordHash = PasswordHasher.hash(password);

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            Transaction tx = session.beginTransaction();

            try {
                Long existing = session.createQuery(
                        "select u.id from User u "
                      + "where u.email = :email",
                        Long.class
                )
                .setParameter("email", normalizedEmail)
                .uniqueResult();

                if (existing != null) {
                    throw new IllegalStateException(
                            "Email already registered"
                    );
                }

                User user = new User(
                        fullName.trim(),
                        normalizedEmail,
                        passwordHash,
                        User.Role.CUSTOMER,
                        LocalDateTime.now()
                );

                session.persist(user);
                session.flush();

                Long id = user.getId();
                tx.commit();
                return id;

            } catch (RuntimeException exception) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw exception;
            }
        }
    }

    @Override
    public AuthenticatedUser authenticate(
            String email,
            String password
    ) {
        String normalizedEmail = normalizeEmail(email);

        if (normalizedEmail == null
                || password == null
                || password.isEmpty()) {
            return null;
        }

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            User user = session.createQuery(
                    "from User u where u.email = :email",
                    User.class
            )
            .setParameter("email", normalizedEmail)
            .uniqueResult();

            if (user == null
                    || !user.isActive()
                    || !PasswordHasher.verify(
                            password,
                            user.getPasswordHash())) {
                return null;
            }

            // Never expose the password hash in the session.
            return new AuthenticatedUser(
                    user.getId(),
                    user.getFullName(),
                    user.getRole()
            );
        }
    }

    private static String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }

        String normalized = email.trim()
                .toLowerCase(Locale.ROOT);

        if (normalized.length() > 254
                || normalized.isEmpty()
                || normalized.contains(" ")
                || normalized.indexOf('@') <= 0
                || normalized.endsWith("@")) {
            return null;
        }

        return normalized;
    }
}
