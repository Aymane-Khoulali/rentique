package ma.uir.awd.dao;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import ma.uir.awd.entity.*;

public interface IApplicationReadDao {
    User.Role activeRole(Long id);
    List<Vehicle> catalogue();
    Set<Long> currentMaintenanceVehicleIds(LocalDateTime now);
    Vehicle publicVehicle(Long id);
    List<Equipment> activeEquipment();
    List<Reservation> customerReservations(Long customerId);
    List<Reservation> staffReservations(LocalDateTime now);
    List<Reservation> readyReservations(LocalDateTime now);
    List<Rental> activeRentals();
    List<Rental> rentalHistory(Long agentId, boolean admin);
    List<Rental> awaitingInvoices();
    List<Invoice> issuedInvoices();
    List<Vehicle> fleet();
    Vehicle fleetVehicle(Long id);
    List<VehicleCategory> activeCategories();
    List<Maintenance> maintenanceRecords();
    List<MaintenanceCorrection> maintenanceCorrections();
    Maintenance maintenanceRecord(Long id);
    List<Vehicle> maintenanceVehicles();
    <T> T namedItem(Class<T> type, Long id);
    <T> List<T> namedItems(Class<T> type);
}
