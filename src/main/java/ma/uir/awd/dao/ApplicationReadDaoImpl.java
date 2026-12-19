package ma.uir.awd.dao;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import ma.uir.awd.entity.*;
import ma.uir.awd.config.HibernateUtil;
import org.hibernate.Session;

public final class ApplicationReadDaoImpl implements IApplicationReadDao {
    @Override
    public User.Role activeRole(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            User user = session.get(User.class, id);
            return user != null && user.isActive() ? user.getRole() : null;
        }
    }

    @Override
    public List<Vehicle> catalogue() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select v from Vehicle v join fetch v.category c where v.active = true and c.active = true order by v.brand, v.model, v.id", Vehicle.class).list();
        }
    }

    @Override
    public Set<Long> currentMaintenanceVehicleIds(LocalDateTime now) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return new HashSet<>(session.createQuery("""
                    select distinct m.vehicle.id from Maintenance m
                    where m.status = :status and m.startDate <= :now and m.endDate > :now
                    """, Long.class).setParameter("status", Maintenance.Status.PLANNED)
                    .setParameter("now", now).list());
        }
    }

    @Override
    public Vehicle publicVehicle(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select v from Vehicle v join fetch v.category c where v.id = :id and v.active = true and c.active = true", Vehicle.class).setParameter("id",id).uniqueResult();
        }
    }

    @Override
    public List<Equipment> activeEquipment() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Equipment e where e.active = true order by e.name", Equipment.class).list();
        }
    }

    @Override
    public List<Reservation> customerReservations(Long customerId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select r from Reservation r join fetch r.vehicle where r.customer.id = :id order by r.createdAt desc, r.id desc", Reservation.class).setParameter("id",customerId).setMaxResults(100).list();
        }
    }

    @Override
    public List<Reservation> staffReservations(LocalDateTime now) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select r from Reservation r join fetch r.customer join fetch r.vehicle where r.status in (:pending,:confirmed) order by case when r.plannedReturnDate <= :now then 2 when r.status = :pending then 0 else 1 end, r.createdAt asc, r.id asc", Reservation.class)
                    .setParameter("pending",Reservation.Status.PENDING).setParameter("confirmed",Reservation.Status.CONFIRMED).setParameter("now",now).setMaxResults(100).list();
        }
    }

    @Override
    public List<Reservation> readyReservations(LocalDateTime now) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select r from Reservation r join fetch r.vehicle v join fetch r.customer where r.status = :status and r.pickupDate <= :now and r.plannedReturnDate > :now and v.active = true and v.status = :vehicleStatus order by r.pickupDate asc, r.id asc",Reservation.class)
                    .setParameter("status",Reservation.Status.CONFIRMED).setParameter("vehicleStatus",Vehicle.Status.AVAILABLE).setParameter("now",now).setMaxResults(100).list();
        }
    }

    @Override
    public List<Rental> activeRentals() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select r from Rental r join fetch r.reservation booking join fetch booking.vehicle where r.status = :status order by r.actualPickupAt desc, r.id desc",Rental.class).setParameter("status",Rental.Status.ACTIVE).setMaxResults(100).list();
        }
    }

    @Override
    public List<Rental> rentalHistory(Long agentId, boolean admin) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var query = session.createQuery("select r from Rental r join fetch r.reservation b join fetch b.vehicle where r.status = :status" + (admin ? "" : " and r.agent.id = :agentId") + " order by r.actualReturnAt desc, r.id desc",Rental.class).setParameter("status",Rental.Status.RETURNED);
            if (!admin) query.setParameter("agentId",agentId);
            return query.setMaxResults(100).list();
        }
    }

    @Override
    public List<Rental> awaitingInvoices() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select r from Rental r join fetch r.reservation b join fetch b.vehicle join fetch b.customer where r.status = :returned and not exists (select i.id from Invoice i where i.rental.id = r.id) order by r.actualReturnAt desc, r.id desc", Rental.class).setParameter("returned",Rental.Status.RETURNED).setMaxResults(100).list();
        }
    }

    @Override
    public List<Invoice> issuedInvoices() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select i from Invoice i join fetch i.rental r join fetch r.reservation b join fetch b.vehicle join fetch b.customer order by i.issuedAt desc, i.id desc",Invoice.class).setMaxResults(100).list();
        }
    }

    @Override
    public List<Vehicle> fleet() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select v from Vehicle v join fetch v.category order by v.id desc",Vehicle.class).setMaxResults(500).list();
        }
    }

    @Override
    public Vehicle fleetVehicle(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select v from Vehicle v join fetch v.category where v.id = :id",Vehicle.class).setParameter("id",id).uniqueResult();
        }
    }

    @Override
    public List<VehicleCategory> activeCategories() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from VehicleCategory where active = true order by name, id",VehicleCategory.class).list();
        }
    }

    @Override
    public List<Maintenance> maintenanceRecords() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select m from Maintenance m join fetch m.vehicle order by m.startDate desc, m.id desc",Maintenance.class).setMaxResults(200).list();
        }
    }

    @Override
    public List<MaintenanceCorrection> maintenanceCorrections() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select c from MaintenanceCorrection c join fetch c.maintenance join fetch c.approvedByUser order by c.correctedAt desc, c.id desc", MaintenanceCorrection.class).setMaxResults(100).list();
        }
    }

    @Override
    public Maintenance maintenanceRecord(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select m from Maintenance m join fetch m.vehicle where m.id = :id",Maintenance.class).setParameter("id",id).uniqueResult();
        }
    }

    @Override
    public List<Vehicle> maintenanceVehicles() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("select v from Vehicle v join fetch v.category where v.active = true order by v.brand, v.model, v.id",Vehicle.class).list();
        }
    }

    @Override
    public <T> T namedItem(Class<T> type, Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(type,id);
        }
    }

    @Override
    public <T> List<T> namedItems(Class<T> type) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from " + type.getSimpleName() + " order by name, id",type).list();
        }
    }

}
