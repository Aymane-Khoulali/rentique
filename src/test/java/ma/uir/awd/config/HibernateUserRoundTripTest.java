package ma.uir.awd.config;

import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.User;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateUserRoundTripTest {

    private HibernateUserRoundTripTest() {
    }

    public static void main(String[] args) {
        SessionFactory factory = null;

        Long[] userIds = new Long[3];

        User.Role[] roles = {
                User.Role.ADMIN,
                User.Role.AGENT,
                User.Role.CUSTOMER
        };

        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 11, 24, 14, 30, 15, 123456000);

        String dummyHash = "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH";

        try {
            factory = HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    for (int i = 0; i < roles.length; i++) {
                        User user = new User(
                                "Synthetic Test User " + i,
                                "rentique-test-" + suffix + "-" + i
                                        + "@example.invalid",
                                dummyHash,
                                roles[i],
                                createdAt
                        );

                        session.persist(user);
                        userIds[i] = user.getId();
                    }

                    session.flush();

                    for (Long id : userIds) {
                        if (id == null) {
                            throw new AssertionError(
                                    "Generated user ID is missing"
                            );
                        }
                    }

                    System.out.println(
                            "PASS: Three synthetic users inserted"
                    );

                    session.clear();

                    for (int i = 0; i < roles.length; i++) {
                        User loaded = session.get(User.class, userIds[i]);

                        if (loaded == null) {
                            throw new AssertionError(
                                    "User retrieval failed"
                            );
                        }

                        if (loaded.getRole() != roles[i]) {
                            throw new AssertionError(
                                    "Role mismatch for " + roles[i]
                            );
                        }

                        if (!loaded.getCreatedAt().equals(createdAt)) {
                            throw new AssertionError(
                                    "Timestamp precision mismatch"
                            );
                        }

                        if (!dummyHash.equals(loaded.getPasswordHash())) {
                            throw new AssertionError(
                                    "Stored hash field mismatch"
                            );
                        }

                        if (!loaded.isActive()) {
                            throw new AssertionError(
                                    "Active flag was not preserved"
                            );
                        }

                        if (!loaded.getEmail().endsWith(
                                "@example.invalid")) {
                            throw new AssertionError(
                                    "Synthetic email mismatch"
                            );
                        }
                    }

                    System.out.println(
                            "PASS: All three users retrieved"
                    );

                    System.out.println(
                            "PASS: ADMIN, AGENT and CUSTOMER enum values"
                    );

                    System.out.println(
                            "PASS: LocalDateTime precision preserved"
                    );

                    System.out.println(
                            "PASS: Synthetic hash field preserved"
                    );

                    System.out.println(
                            "PASS: Active flags and emails preserved"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                for (Long id : userIds) {
                    if (id != null
                            && verification.get(User.class, id) != null) {
                        throw new AssertionError(
                                "Test user remained after rollback"
                        );
                    }
                }
            }

            System.out.println(
                    "PASS: Rollback removed all three users"
            );

            System.out.println(
                    "Hibernate User round-trip: 7 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
