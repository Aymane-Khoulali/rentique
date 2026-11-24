package ma.uir.awd.config;

import java.math.BigDecimal;
import java.sql.SQLException;

import ma.uir.awd.entity.AgencySettings;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateAgencySettingsRoundTripTest {

    private HibernateAgencySettingsRoundTripTest() {
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            verifyRoundTrip(factory);

            verifyInvalidSettings(
                    factory,
                    new BigDecimal("101.00"),
                    new BigDecimal("50.00"),
                    "VAT above 100 rejected"
            );

            verifyInvalidSettings(
                    factory,
                    new BigDecimal("-1.00"),
                    new BigDecimal("50.00"),
                    "Negative VAT rejected"
            );

            verifyInvalidSettings(
                    factory,
                    new BigDecimal("20.00"),
                    new BigDecimal("-5.00"),
                    "Negative late fee rejected"
            );

            System.out.println(
                    "Hibernate AgencySettings integration: "
                            + "9 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static void verifyRoundTrip(
            SessionFactory factory
    ) {
        Long settingsId = null;

        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();

            try {
                AgencySettings settings = new AgencySettings(
                        new BigDecimal("20.25"),
                        new BigDecimal("175.50"),
                        "MAD"
                );

                session.persist(settings);
                session.flush();

                settingsId = settings.getId();

                if (settingsId == null) {
                    throw new AssertionError(
                            "AgencySettings ID was not generated"
                    );
                }

                System.out.println(
                        "PASS: AgencySettings inserted"
                );

                session.clear();

                AgencySettings loaded =
                        session.get(AgencySettings.class, settingsId);

                if (loaded == null) {
                    throw new AssertionError(
                            "AgencySettings retrieval failed"
                    );
                }

                System.out.println(
                        "PASS: AgencySettings retrieved"
                );

                if (loaded.getVatRate().compareTo(
                        new BigDecimal("20.25")) != 0) {
                    throw new AssertionError(
                            "VAT rate precision mismatch"
                    );
                }

                System.out.println(
                        "PASS: VAT precision preserved"
                );

                if (loaded.getLateFeePerDay().compareTo(
                        new BigDecimal("175.50")) != 0) {
                    throw new AssertionError(
                            "Late fee precision mismatch"
                    );
                }

                System.out.println(
                        "PASS: Late fee precision preserved"
                );

                if (!"MAD".equals(loaded.getCurrencyCode())) {
                    throw new AssertionError(
                            "Currency code mismatch"
                    );
                }

                System.out.println(
                        "PASS: MAD currency preserved"
                );

            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }

        if (settingsId == null) {
            throw new AssertionError(
                    "Settings ID unavailable for rollback check"
            );
        }

        try (Session verification = factory.openSession()) {
            if (verification.get(
                    AgencySettings.class, settingsId) != null) {
                throw new AssertionError(
                        "Settings remained after rollback"
                );
            }
        }

        System.out.println(
                "PASS: Transaction rollback verified"
        );
    }

    private static void verifyInvalidSettings(
            SessionFactory factory,
            BigDecimal vat,
            BigDecimal lateFee,
            String message
    ) {
        boolean checkConstraintRejected = false;

        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();

            try {
                AgencySettings invalid = new AgencySettings(
                        vat,
                        lateFee,
                        "MAD"
                );

                session.persist(invalid);
                session.flush();

            } catch (RuntimeException exception) {
                checkConstraintRejected =
                        isMySqlCheckViolation(exception);

                if (!checkConstraintRejected) {
                    throw exception;
                }

            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }

        if (!checkConstraintRejected) {
            throw new AssertionError(
                    "Database accepted invalid settings: " + message
            );
        }

        System.out.println("PASS: " + message);
    }

    private static boolean isMySqlCheckViolation(
            Throwable exception
    ) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof SQLException) {
                SQLException sqlException =
                        (SQLException) current;

                if (sqlException.getErrorCode() == 3819) {
                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}
