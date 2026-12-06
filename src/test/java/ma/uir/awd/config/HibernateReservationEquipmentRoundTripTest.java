package ma.uir.awd.config;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.metier.service.impl.EquipmentServiceImpl;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.ReservationEquipment;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateReservationEquipmentRoundTripTest {

    private HibernateReservationEquipmentRoundTripTest() {
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            verifyRoundTrip(factory);
            verifyCatalogueChangesPreserveAgreement(factory);

            verifyConstraint(factory, "DUPLICATE", 1062);
            verifyConstraint(factory, "ZERO_QUANTITY", 3819);
            verifyConstraint(factory, "NEGATIVE_PRICE", 3819);

            System.out.println(
                    "Hibernate ReservationEquipment integration: "
                            + "10 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static final class Fixture {
        Long categoryId;
        Long vehicleId;
        Long customerId;
        Long reservationId;
        Long equipmentId;

        Reservation reservation;
        Equipment equipment;
    }

    private static Fixture createFixture(Session session) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 5, 10, 15, 30);

        VehicleCategory category = new VehicleCategory(
                "Equipment Test " + suffix,
                "Temporary integration test"
        );
        session.persist(category);

        Vehicle vehicle = new Vehicle(
                category,
                "Toyota",
                "Corolla",
                "EQ-" + suffix,
                Vehicle.FuelType.HYBRID,
                Vehicle.Gearbox.AUTOMATIC,
                5,
                new BigDecimal("650.00"),
                20000
        );
        session.persist(vehicle);

        User customer = new User(
                "Synthetic Equipment Customer",
                "equipment-" + suffix.toLowerCase()
                        + "@example.invalid",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                User.Role.CUSTOMER,
                createdAt
        );
        session.persist(customer);

        Reservation reservation = new Reservation(
                customer,
                vehicle,
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 13, 18, 0),
                new BigDecimal("650.00"),
                createdAt
        );
        session.persist(reservation);

        Equipment equipment = new Equipment(
                "GPS Test " + suffix,
                new BigDecimal("45.00"),
                Equipment.Kind.PHYSICAL
        );
        session.persist(equipment);

        session.flush();

        Fixture fixture = new Fixture();

        fixture.categoryId = category.getId();
        fixture.vehicleId = vehicle.getId();
        fixture.customerId = customer.getId();
        fixture.reservationId = reservation.getId();
        fixture.equipmentId = equipment.getId();

        fixture.reservation = reservation;
        fixture.equipment = equipment;

        return fixture;
    }

    private static void verifyRoundTrip(
            SessionFactory factory
    ) {
        Fixture fixture;
        Long associationId = null;

        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();

            try {
                fixture = createFixture(session);

                ReservationEquipment association =
                        new ReservationEquipment(
                                fixture.reservation,
                                fixture.equipment,
                                2,
                                new BigDecimal("39.75")
                        );

                session.persist(association);
                session.flush();

                associationId = association.getId();

                if (associationId == null) {
                    throw new AssertionError(
                            "Association ID was not generated"
                    );
                }

                System.out.println(
                        "PASS: ReservationEquipment inserted"
                );

                session.clear();

                ReservationEquipment loaded = session.get(
                        ReservationEquipment.class,
                        associationId
                );

                if (loaded == null) {
                    throw new AssertionError(
                            "ReservationEquipment retrieval failed"
                    );
                }

                System.out.println(
                        "PASS: ReservationEquipment retrieved"
                );

                if (!loaded.getReservation().getId()
                        .equals(fixture.reservationId)) {
                    throw new AssertionError(
                            "Reservation relationship mismatch"
                    );
                }

                System.out.println(
                        "PASS: Reservation foreign key preserved"
                );

                if (!loaded.getEquipment().getId()
                        .equals(fixture.equipmentId)) {
                    throw new AssertionError(
                            "Equipment relationship mismatch"
                    );
                }

                System.out.println(
                        "PASS: Equipment foreign key preserved"
                );

                if (loaded.getQuantity() != 2
                        || loaded.getAgreedDailyPrice().compareTo(
                        new BigDecimal("39.75")) != 0) {
                    throw new AssertionError(
                            "Quantity or agreed price mismatch"
                    );
                }

                System.out.println(
                        "PASS: Quantity and BigDecimal price preserved"
                );

            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }

        if (associationId == null) {
            throw new AssertionError(
                    "Missing ID for rollback verification"
            );
        }

        try (Session verification = factory.openSession()) {
            if (verification.get(
                    ReservationEquipment.class,
                    associationId
            ) != null) {
                throw new AssertionError(
                        "Association remained after rollback"
                );
            }
        }

        System.out.println(
                "PASS: Association rollback verified"
        );
    }

    private static void verifyCatalogueChangesPreserveAgreement(SessionFactory factory) {
        Fixture fixture;
        Long associationId;
        BigDecimal agreedPrice = new BigDecimal("39.75");
        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();
            fixture = createFixture(session);
            associationId = (Long) session.save(
                    new ReservationEquipment(fixture.reservation, fixture.equipment, 2, agreedPrice));
            transaction.commit();
        }

        try {
            var service = new EquipmentServiceImpl();
            service.updateEquipment(fixture.equipmentId, fixture.equipment.getName(),
                    new BigDecimal("50.00"), "PHYSICAL");
            service.deactivateEquipment(fixture.equipmentId);
            try (Session session = factory.openSession()) {
                ReservationEquipment loaded = session.get(ReservationEquipment.class, associationId);
                if (loaded == null || loaded.getAgreedDailyPrice().compareTo(agreedPrice) != 0
                        || loaded.getQuantity() != 2 || loaded.getEquipment().isActive()
                        || !fixture.equipmentId.equals(loaded.getEquipment().getId())) {
                    throw new AssertionError("Catalogue changes altered the historical agreement");
                }
            }
        } finally {
            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();
                session.delete(session.load(ReservationEquipment.class, associationId));
                session.delete(session.load(Reservation.class, fixture.reservationId));
                session.delete(session.load(Equipment.class, fixture.equipmentId));
                session.delete(session.load(Vehicle.class, fixture.vehicleId));
                session.delete(session.load(VehicleCategory.class, fixture.categoryId));
                session.delete(session.load(User.class, fixture.customerId));
                transaction.commit();
            }
        }
    }

    private static void verifyConstraint(
            SessionFactory factory,
            String scenario,
            int expectedErrorCode
    ) {
        boolean rejected = false;

        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();

            try {
                Fixture fixture = createFixture(session);

                if ("DUPLICATE".equals(scenario)) {
                    session.persist(new ReservationEquipment(
                            fixture.reservation,
                            fixture.equipment,
                            1,
                            new BigDecimal("25.00")
                    ));

                    session.flush();

                    session.persist(new ReservationEquipment(
                            fixture.reservation,
                            fixture.equipment,
                            2,
                            new BigDecimal("30.00")
                    ));

                } else if ("ZERO_QUANTITY".equals(scenario)) {
                    session.persist(new ReservationEquipment(
                            fixture.reservation,
                            fixture.equipment,
                            0,
                            new BigDecimal("25.00")
                    ));

                } else if ("NEGATIVE_PRICE".equals(scenario)) {
                    session.persist(new ReservationEquipment(
                            fixture.reservation,
                            fixture.equipment,
                            1,
                            new BigDecimal("-10.00")
                    ));

                } else {
                    throw new IllegalArgumentException(
                            "Unknown test scenario: " + scenario
                    );
                }

                session.flush();

            } catch (RuntimeException exception) {
                rejected = containsSqlError(
                        exception,
                        expectedErrorCode
                );

                if (!rejected) {
                    throw exception;
                }

            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }

        if (!rejected) {
            throw new AssertionError(
                    "Database accepted invalid scenario: " + scenario
            );
        }

        System.out.println(
                "PASS: Database rejected " + scenario
        );
    }

    private static boolean containsSqlError(
            Throwable exception,
            int expectedErrorCode
    ) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof SQLException) {
                SQLException sqlException =
                        (SQLException) current;

                if (sqlException.getErrorCode()
                        == expectedErrorCode) {
                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}
