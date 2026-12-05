package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateReservationRoundTripTest {

    private HibernateReservationRoundTripTest() {
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 5, 10, 15, 30, 123456000);

        LocalDateTime pickup =
                LocalDateTime.of(2027, 1, 10, 9, 30);

        LocalDateTime plannedReturn =
                LocalDateTime.of(2027, 1, 14, 17, 45);

        BigDecimal agreedRate = new BigDecimal("675.50");

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long reservationId = null;

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    VehicleCategory category = new VehicleCategory(
                            "Reservation Test " + suffix,
                            "Temporary reservation test category"
                    );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "RES-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("700.00"),
                            18000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Synthetic Reservation Customer",
                            "reservation-" + suffix.toLowerCase()
                                    + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            createdAt
                    );
                    session.persist(customer);

                    Reservation reservation = new Reservation(
                            customer,
                            vehicle,
                            pickup,
                            plannedReturn,
                            agreedRate,
                            createdAt
                    );
                    session.persist(reservation);
                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    customerId = customer.getId();
                    reservationId = reservation.getId();

                    if (categoryId == null
                            || vehicleId == null
                            || customerId == null
                            || reservationId == null) {
                        throw new AssertionError(
                                "Generated identifiers are missing"
                        );
                    }

                    System.out.println(
                            "PASS: Category, vehicle, customer and reservation inserted"
                    );

                    session.clear();

                    Reservation loaded =
                            session.get(Reservation.class, reservationId);

                    if (loaded == null) {
                        throw new AssertionError(
                                "Reservation retrieval failed"
                        );
                    }

                    System.out.println(
                            "PASS: Reservation retrieved from MySQL"
                    );

                    if (!loaded.getCustomer().getId()
                            .equals(customerId)
                            || loaded.getCustomer().getRole()
                            != User.Role.CUSTOMER) {
                        throw new AssertionError(
                                "Reservation customer relationship mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Reservation-to-Customer relationship"
                    );

                    if (!loaded.getVehicle().getId()
                            .equals(vehicleId)
                            || !loaded.getVehicle()
                            .getCategory().getId().equals(categoryId)) {
                        throw new AssertionError(
                                "Reservation vehicle relationship mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Reservation-to-Vehicle relationship"
                    );

                    if (!pickup.equals(loaded.getPickupDate())
                            || !plannedReturn.equals(
                            loaded.getPlannedReturnDate())
                            || !createdAt.equals(loaded.getCreatedAt())
                            || loaded.getCancelledAt() != null) {
                        throw new AssertionError(
                                "Reservation timestamps changed"
                        );
                    }

                    System.out.println(
                            "PASS: Reservation timestamps and nullable cancellation preserved"
                    );

                    if (loaded.getAgreedDailyRate()
                            .compareTo(agreedRate) != 0) {
                        throw new AssertionError(
                                "Agreed daily rate precision mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Agreed daily rate precision preserved"
                    );

                    if (loaded.getStatus()
                            != Reservation.Status.PENDING) {
                        throw new AssertionError(
                                "Default reservation status mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: PENDING default status preserved"
                    );

                    for (Reservation.Status status
                            : Reservation.Status.values()) {
                        loaded.setStatus(status);
                        session.flush();
                        session.clear();

                        loaded = session.get(
                                Reservation.class,
                                reservationId
                        );

                        if (loaded == null
                                || loaded.getStatus() != status) {
                            throw new AssertionError(
                                    "Reservation status round-trip failed: "
                                            + status
                            );
                        }
                    }

                    System.out.println(
                            "PASS: All six reservation status enum values"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                if (verification.get(
                        Reservation.class, reservationId) != null
                        || verification.get(
                        User.class, customerId) != null
                        || verification.get(
                        Vehicle.class, vehicleId) != null
                        || verification.get(
                        VehicleCategory.class, categoryId) != null) {
                    throw new AssertionError(
                            "Test records remained after rollback"
                    );
                }
            }

            System.out.println(
                    "PASS: Rollback removed all four test records"
            );

            System.out.println(
                    "Hibernate Reservation round-trip: "
                            + "9 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
