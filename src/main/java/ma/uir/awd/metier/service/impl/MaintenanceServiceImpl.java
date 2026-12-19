package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession;
import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;

import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.MaintenanceCorrection;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.metier.service.MaintenanceService;
import ma.uir.awd.metier.validation.MaintenanceValidator;

public final class MaintenanceServiceImpl implements MaintenanceService {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();
    private record Details(LocalDateTime start, LocalDateTime end, String type,
                           BigDecimal cost, int mileage, String notes) {
        Details {
            MaintenanceValidator.validatePeriod(start, end);
            start = start.truncatedTo(ChronoUnit.MICROS);
            end = end.truncatedTo(ChronoUnit.MICROS);
            validateStoredPeriod(start, end);
            MaintenanceValidator.validateType(type);
            type = type.trim();
            MaintenanceValidator.validateCost(cost);
            cost = cost.setScale(2);
            MaintenanceValidator.validateMileage(mileage);
            validateText(notes);
        }

        void apply(Maintenance maintenance) {
            maintenance.setStartDate(start);
            maintenance.setEndDate(end);
            maintenance.setType(type);
            maintenance.setCost(cost);
            maintenance.setMileage(mileage);
            maintenance.setNotes(notes);
        }
    }

    @Override
    public Long scheduleMaintenance(Long vehicleId, LocalDateTime start, LocalDateTime end,
                                    String type, BigDecimal cost, int mileage, String notes) {
        Details details = new Details(start, end, type, cost, mileage, notes);
        return FleetTransactions.run(session -> {
            Vehicle vehicle = VehicleServiceImpl.requireVehicle(session, vehicleId, Lock.PESSIMISTIC_WRITE);
            rejectConflicts(session, vehicleId, details, null);
            Long id = (Long) session.save(new Maintenance(vehicle, details.start(), details.end(),
                    details.type(), details.cost(), details.mileage(), details.notes()));
            synchronizeVehicle(session, vehicle, LocalDateTime.now());
            return id;
        });
    }

    @Override
    public void updatePlannedMaintenance(Long id, LocalDateTime start, LocalDateTime end,
                                         String type, BigDecimal cost, int mileage, String notes) {
        Details details = new Details(start, end, type, cost, mileage, notes);
        FleetTransactions.run(session -> {
            Long vehicleId = vehicleIdForMaintenance(id);
            Vehicle vehicle = VehicleServiceImpl.requireVehicle(session, vehicleId, Lock.PESSIMISTIC_WRITE);
            Maintenance maintenance = requireStatus(session, id, Maintenance.Status.PLANNED);
            verifyVehicle(maintenance, vehicleId);
            rejectConflicts(session, vehicleId, details, id);
            details.apply(maintenance);
            synchronizeVehicle(session, vehicle, LocalDateTime.now());
            return null;
        });
    }

    @Override
    public void completeMaintenance(Long id) {
        transition(id, Maintenance.Status.COMPLETED);
    }

    @Override
    public void cancelPlannedMaintenance(Long id) {
        transition(id, Maintenance.Status.CANCELLED);
    }

    private static void transition(Long id, Maintenance.Status status) {
        FleetTransactions.run(session -> {
            Long vehicleId = vehicleIdForMaintenance(id);
            Vehicle vehicle = VehicleServiceImpl.requireVehicle(session, vehicleId, Lock.PESSIMISTIC_WRITE);
            Maintenance maintenance = requireStatus(session, id, Maintenance.Status.PLANNED);
            verifyVehicle(maintenance, vehicleId);
            maintenance.setStatus(status);
            synchronizeVehicle(session, vehicle, LocalDateTime.now());
            return null;
        });
    }

    private static void synchronizeVehicle(IDataSession session, Vehicle vehicle, LocalDateTime now) {
        if (vehicle.getStatus() == Vehicle.Status.RENTED) return;
        session.flush();
        boolean inMaintenance = session.query(QueryKey.CURRENT_PLANNED_MAINTENANCE_COUNT, Long.class)
                .setParameter("vehicleId", vehicle.getId())
                .setParameter("status", Maintenance.Status.PLANNED)
                .setParameter("now", now).uniqueResult() > 0;
        vehicle.setStatus(inMaintenance ? Vehicle.Status.MAINTENANCE : Vehicle.Status.AVAILABLE);
    }

    @Override
    public void correctCompletedMaintenance(Long id, String fieldName, String newValue,
                                            String reason, Long approvingAdminId) {
        if (fieldName == null || reason == null || reason.isBlank()
                || approvingAdminId == null || approvingAdminId <= 0) {
            throw new IllegalArgumentException("Correction requires a field, reason and approving administrator");
        }
        validateText(reason);
        FleetTransactions.run(session -> {
            Long vehicleId = vehicleIdForMaintenance(id);
            VehicleServiceImpl.requireVehicle(session, vehicleId, Lock.PESSIMISTIC_WRITE);
            Maintenance maintenance = requireStatus(session, id, Maintenance.Status.COMPLETED);
            verifyVehicle(maintenance, vehicleId);
            User admin = session.get(User.class, approvingAdminId, Lock.PESSIMISTIC_READ);
            if (admin == null || !admin.isActive() || admin.getRole() != User.Role.ADMIN) {
                throw new IllegalArgumentException("Approval requires an active administrator");
            }

            String oldValue = fieldValue(maintenance, fieldName);
            applyCorrection(maintenance, fieldName, newValue);
            String persistedValue = fieldValue(maintenance, fieldName);
            if (Objects.equals(oldValue, persistedValue)) {
                throw new IllegalArgumentException("Correction must change the stored value");
            }
            session.persist(new MaintenanceCorrection(maintenance, admin, fieldName, oldValue,
                    persistedValue, reason.trim(), LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS)));
            return null;
        });
    }

    private static String fieldValue(Maintenance maintenance, String field) {
        return switch (field) {
            case "startDate" -> maintenance.getStartDate().toString();
            case "endDate" -> maintenance.getEndDate().toString();
            case "type" -> maintenance.getType();
            case "cost" -> maintenance.getCost().toPlainString();
            case "mileage" -> Integer.toString(maintenance.getMileage());
            case "notes" -> maintenance.getNotes();
            default -> throw new IllegalArgumentException("Unsupported correction field: " + field);
        };
    }

    private static void applyCorrection(Maintenance maintenance, String field, String value) {
        if (value == null && !"notes".equals(field)) {
            throw new IllegalArgumentException("Correction value is required for " + field);
        }
        try {
            switch (field) {
                case "startDate" -> {
                    LocalDateTime start = LocalDateTime.parse(value).truncatedTo(ChronoUnit.MICROS);
                    validateStoredPeriod(start, maintenance.getEndDate());
                    maintenance.setStartDate(start);
                }
                case "endDate" -> {
                    LocalDateTime end = LocalDateTime.parse(value).truncatedTo(ChronoUnit.MICROS);
                    validateStoredPeriod(maintenance.getStartDate(), end);
                    maintenance.setEndDate(end);
                }
                case "type" -> {
                    MaintenanceValidator.validateType(value);
                    maintenance.setType(value.trim());
                }
                case "cost" -> {
                    BigDecimal cost = new BigDecimal(value);
                    MaintenanceValidator.validateCost(cost);
                    maintenance.setCost(cost.setScale(2));
                }
                case "mileage" -> {
                    int mileage = Integer.parseInt(value);
                    MaintenanceValidator.validateMileage(mileage);
                    maintenance.setMileage(mileage);
                }
                case "notes" -> {
                    validateText(value);
                    maintenance.setNotes(value);
                }
                default -> throw new IllegalArgumentException("Unsupported correction field: " + field);
            }
        } catch (DateTimeParseException | NumberFormatException invalid) {
            throw new IllegalArgumentException("Invalid correction value for " + field, invalid);
        }
    }

    private static void validateStoredPeriod(LocalDateTime start, LocalDateTime end) {
        MaintenanceValidator.validatePeriod(start, end);
        if (start.getYear() < 1000 || end.getYear() > 9999) {
            throw new IllegalArgumentException("Maintenance dates exceed the database range");
        }
    }

    @Override
    public List<Long> getVehicleMaintenanceHistory(Long vehicleId) {
        return FleetTransactions.run(session -> {
            VehicleServiceImpl.requireVehicle(session, vehicleId, Lock.NONE);
            return session.query(QueryKey.MAINTENANCE_IDS_FOR_VEHICLE,
                    Long.class).setParameter("vehicle", vehicleId).list();
        });
    }

    private static Long vehicleIdForMaintenance(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("A valid maintenance ID is required");
        }

        // Lookup happens in a separate read-only session so the
        // mutation transaction can lock the vehicle first.
        try (IDataSession lookup = persistence.open()) {
            Maintenance record = lookup.get(Maintenance.class, id);
            if (record == null) {
                throw new IllegalArgumentException("Unknown maintenance ID: " + id);
            }
            return record.getVehicle().getId();
        }
    }

    private static void verifyVehicle(Maintenance maintenance, Long vehicleId) {
        if (!vehicleId.equals(maintenance.getVehicle().getId())) {
            throw new IllegalStateException(
                    "Maintenance vehicle changed during operation");
        }
    }

    private static Maintenance requireStatus(IDataSession session, Long id, Maintenance.Status status) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("A valid maintenance ID is required");
        }
        Maintenance maintenance = session.get(Maintenance.class, id, Lock.PESSIMISTIC_WRITE);
        if (maintenance == null) {
            throw new IllegalArgumentException("Unknown maintenance ID: " + id);
        }
        if (maintenance.getStatus() != status) {
            throw new IllegalStateException("Maintenance " + id + " must be " + status);
        }
        return maintenance;
    }

    private static void rejectConflicts(IDataSession session, Long vehicleId, Details details, Long excludedId) {
        boolean reserved = overlaps(session,
                QueryKey.MAINTENANCE_CONFLICT_RESERVATION,
                vehicleId, details, Reservation.Status.CONFIRMED, null);
        if (reserved) {
            throw conflict(vehicleId, details, "a confirmed reservation");
        }
        // An ACTIVE rental blocks maintenance even after
        // its planned return time: the vehicle is still out.
        boolean rented = !session.query(QueryKey.ACTIVE_RENTAL_BEFORE_MAINTENANCE_END,
                Long.class)
                .setParameter("vehicle", vehicleId)
                .setParameter("status", Rental.Status.ACTIVE)
                .setParameter("end", details.end())
                .setMaxResults(1)
                .list()
                .isEmpty();
        if (rented) {
            throw conflict(vehicleId, details, "an active rental");
        }
        boolean planned = overlaps(session,
                excludedId == null ? QueryKey.MAINTENANCE_CONFLICT_PLANNED : QueryKey.MAINTENANCE_CONFLICT_PLANNED_EXCLUDING,
                vehicleId, details, Maintenance.Status.PLANNED, excludedId);
        if (planned) {
            throw conflict(vehicleId, details, "planned maintenance");
        }
    }

    private static boolean overlaps(IDataSession session, QueryKey key, Long vehicleId,
                                    Details details, Enum<?> status, Long excludedId) {
        var query = session.query(key, Long.class)
                .setParameter("vehicle", vehicleId)
                .setParameter("status", status)
                .setParameter("start", details.start())
                .setParameter("end", details.end())
                .setMaxResults(1);
        if (excludedId != null) {
            query.setParameter("excluded", excludedId);
        }
        return !query.list().isEmpty();
    }

    private static IllegalStateException conflict(Long vehicleId, Details details, String allocation) {
        return new IllegalStateException("Vehicle " + vehicleId + " has " + allocation
                + " overlapping [" + details.start() + ", " + details.end() + ")");
    }

    private static void validateText(String text) {
        if (text != null && text.getBytes(StandardCharsets.UTF_8).length > 65535) {
            throw new IllegalArgumentException("Maintenance text exceeds the database limit");
        }
    }
}
