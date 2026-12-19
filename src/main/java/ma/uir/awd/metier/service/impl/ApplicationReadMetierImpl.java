package ma.uir.awd.metier.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import ma.uir.awd.entity.*;
import ma.uir.awd.dao.IApplicationReadDao;
import ma.uir.awd.dao.ApplicationReadDaoImpl;
import ma.uir.awd.metier.service.IApplicationReadMetier;

public final class ApplicationReadMetierImpl implements IApplicationReadMetier {
    private final IApplicationReadDao dao = new ApplicationReadDaoImpl();

    @Override
    public User.Role activeRole(Long id) {
        return dao.activeRole(id);
    }

    @Override
    public List<Vehicle> catalogue() {
        return withCurrentMaintenance(dao.catalogue());
    }

    @Override
    public Vehicle publicVehicle(Long id) {
        Vehicle vehicle = dao.publicVehicle(id);
        if (vehicle != null) withCurrentMaintenance(List.of(vehicle));
        return vehicle;
    }

    @Override
    public List<Equipment> activeEquipment() {
        return dao.activeEquipment();
    }

    @Override
    public List<Reservation> customerReservations(Long customerId) {
        return dao.customerReservations(customerId);
    }

    @Override
    public List<Reservation> staffReservations(LocalDateTime now) {
        return dao.staffReservations(now);
    }

    @Override
    public List<Reservation> readyReservations(LocalDateTime now) {
        return dao.readyReservations(now);
    }

    @Override
    public List<Rental> activeRentals() {
        return dao.activeRentals();
    }

    @Override
    public List<Rental> rentalHistory(Long agentId, boolean admin) {
        return dao.rentalHistory(agentId, admin);
    }

    @Override
    public List<Rental> awaitingInvoices() {
        return dao.awaitingInvoices();
    }

    @Override
    public List<Invoice> issuedInvoices() {
        return dao.issuedInvoices();
    }

    @Override
    public List<Vehicle> fleet() {
        return withCurrentMaintenance(dao.fleet());
    }

    @Override
    public Vehicle fleetVehicle(Long id) {
        Vehicle vehicle = dao.fleetVehicle(id);
        if (vehicle != null) withCurrentMaintenance(List.of(vehicle));
        return vehicle;
    }

    @Override
    public List<VehicleCategory> activeCategories() {
        return dao.activeCategories();
    }

    @Override
    public List<Maintenance> maintenanceRecords() {
        return dao.maintenanceRecords();
    }

    @Override
    public List<MaintenanceCorrection> maintenanceCorrections() {
        return dao.maintenanceCorrections();
    }

    @Override
    public Maintenance maintenanceRecord(Long id) {
        return dao.maintenanceRecord(id);
    }

    @Override
    public List<Vehicle> maintenanceVehicles() {
        return withCurrentMaintenance(dao.maintenanceVehicles());
    }

    @Override
    public <T> T namedItem(Class<T> type, Long id) {
        return dao.namedItem(type, id);
    }

    @Override
    public <T> List<T> namedItems(Class<T> type) {
        return dao.namedItems(type);
    }

    private List<Vehicle> withCurrentMaintenance(List<Vehicle> vehicles) {
        var inMaintenance = dao.currentMaintenanceVehicleIds(LocalDateTime.now());
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getStatus() == Vehicle.Status.AVAILABLE && inMaintenance.contains(vehicle.getId())) {
                // These entities are detached. The displayed status reflects the current planned window.
                vehicle.setStatus(Vehicle.Status.MAINTENANCE);
            }
        }
        return vehicles;
    }
}
