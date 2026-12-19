package ma.uir.awd.dao;

/** Named persistence queries, isolated from business decisions. */
public enum QueryKey {
    ACTIVE_EQUIPMENT_IDS("select id from Equipment where active = true order by id"),

    ACTIVE_RENTAL_BEFORE_MAINTENANCE_END("select r.id from Rental r "
                        + "where r.reservation.vehicle.id = :vehicle "
                        + "and r.status = :status "
                        + "and r.actualPickupAt < :end"),

    ACTIVE_RENTAL_COUNT_FOR_CATEGORY("select count(r.id) from Rental r "
                        + "where r.reservation.vehicle.category.id = :categoryId "
                        + "and r.status = :status"),

    ACTIVE_RENTAL_COUNT_FOR_VEHICLE("select count(r.id) from Rental r "
                      + "where r.reservation.vehicle.id = :vehicleId "
                      + "and r.status = :status"),

    ACTIVE_RENTAL_IDS_FOR_VEHICLE("select id from Rental where reservation.vehicle.id = :vehicleId and status = :status"),

    AGENCY_SETTINGS("from AgencySettings order by id"),

    AGENCY_SETTINGS_LOCK("""
                SELECT id FROM schema_metadata
                WHERE metadata_key = 'agency_settings_write_lock' FOR UPDATE
                """),

    CATEGORY_IDS("select id from VehicleCategory order by id"),

    CONFIRMED_RESERVATION_OVERLAP("select count(r.id) "
              + "from Reservation r "
              + "where r.vehicle.id = :vehicleId "
              + "and r.status in (:confirmed, :pickedUp) "
              + "and r.pickupDate < :requestedEnd "
              + "and r.plannedReturnDate > :requestedStart"),

    CONFIRMED_RESERVATION_OVERLAP_EXCLUDING("select count(r.id) "
              + "from Reservation r "
              + "where r.vehicle.id = :vehicleId "
              + "and r.status in (:confirmed, :pickedUp) "
              + "and r.pickupDate < :requestedEnd "
              + "and r.plannedReturnDate > :requestedStart" + " and r.id <> :excludedId"),

    CURRENT_PLANNED_MAINTENANCE_COUNT("""
                select count(m.id) from Maintenance m
                where m.vehicle.id = :vehicleId and m.status = :status
                and m.startDate <= :now and m.endDate > :now
                """),

    EQUIPMENT_IDS("select id from Equipment order by id"),

    FUTURE_CONFIRMED_COUNT_FOR_CATEGORY("select count(r.id) from Reservation r "
                        + "where r.vehicle.category.id = :categoryId "
                        + "and r.status = :status "
                        + "and r.plannedReturnDate > :now"),

    FUTURE_CONFIRMED_COUNT_FOR_VEHICLE("select count(r.id) from Reservation r "
                + "where r.vehicle.id = :vehicleId "
                + "and r.status = :status "
                + "and r.plannedReturnDate > :now"),

    FUTURE_CONFIRMED_IDS_FOR_VEHICLE("select id from Reservation where vehicle.id = :vehicleId and status = :status "
                                + "and plannedReturnDate > :now"),

    IDENTICAL_PENDING_RESERVATION("select r.id from Reservation r "
                              + "where r.customer.id = :customerId "
                              + "and r.vehicle.id = :vehicleId "
                              + "and r.pickupDate = :pickupDate "
                              + "and r.plannedReturnDate = :returnDate "
                              + "and r.status = :status "
                              + "order by r.id desc"),

    INVOICES_FOR_CUSTOMER("""
                    select i from Invoice i
                    join fetch i.rental rental
                    join fetch rental.reservation reservation
                    join fetch reservation.vehicle
                    where reservation.customer.id = :customerId
                    order by i.issuedAt desc, i.id desc
                    """),

    INVOICE_IDS_FOR_CUSTOMER("select i.id from Invoice i "
                  + "where i.rental.reservation.customer.id = :customerId "
                  + "order by i.issuedAt desc, i.id desc"),

    INVOICE_ID_FOR_RENTAL("select i.id from Invoice i "
              + "where i.rental.id = :rentalId"),

    MAINTENANCE_AT_RETURN_COUNT("select count(m.id) "
                      + "from Maintenance m "
                      + "where m.vehicle.id = :vehicleId "
                      + "and m.status = :planned "
                      + "and m.startDate <= :returnAt "
                      + "and m.endDate > :returnAt"),

    MAINTENANCE_CONFLICT_PLANNED("select id from Maintenance where vehicle.id = :vehicle and status = :status and startDate < :end and endDate > :start"),

    MAINTENANCE_CONFLICT_PLANNED_EXCLUDING("select id from Maintenance where vehicle.id = :vehicle and status = :status and startDate < :end and endDate > :start" + " and id <> :excluded"),

    MAINTENANCE_CONFLICT_RESERVATION("select id from Reservation where vehicle.id = :vehicle and status = :status and pickupDate < :end and plannedReturnDate > :start"),

    MAINTENANCE_IDS_FOR_VEHICLE("select id from Maintenance where vehicle.id = :vehicle order by startDate desc, id desc"),

    MAINTENANCE_OVERLAP_COUNT("select count(m.id) "
                              + "from Maintenance m "
                              + "where m.vehicle.id = :vehicleId "
                              + "and m.status = :status "
                              + "and m.startDate < :endDate "
                              + "and m.endDate > :startDate"),

    RENTAL_COUNT_FOR_RESERVATION("select count(r.id) "
                      + "from Rental r "
                      + "where r.reservation.id = :reservationId"),

    RENTAL_IDS_BY_STATUS("select r.id from Rental r "
                  + "where r.status = :status "
                  + "order by r.actualPickupAt desc, r.id desc"),

    RENTAL_IDS_FOR_CUSTOMER("select r.id from Rental r "
                  + "where r.reservation.customer.id = :customerId "
                  + "order by r.actualPickupAt desc, r.id desc"),

    RENTAL_IDS_FOR_VEHICLE("select r.id from Rental r "
                  + "where r.reservation.vehicle.id = :vehicleId "
                  + "order by r.actualPickupAt desc, r.id desc"),

    RESERVATION_EQUIPMENT("from ReservationEquipment re "
                      + "where re.reservation.id = :reservationId"),

    RESERVATION_EQUIPMENT_IDS("select e.equipment.id from ReservationEquipment e where e.reservation.id = :id"),

    RESERVATION_IDS_FOR_CUSTOMER("select r.id from Reservation r "
                  + "where r.customer.id = :customerId "
                  + "order by r.createdAt desc, r.id desc"),

    RESERVATION_IDS_FOR_VEHICLE("select r.id from Reservation r "
                  + "where r.vehicle.id = :vehicleId "
                  + "order by r.createdAt desc, r.id desc"),

    REVENUE_GROUPS("""
                select year(i.issuedAt), month(i.issuedAt), c.id, c.name, count(i.id), sum(i.grandTotal)
                from Invoice i
                join i.rental r
                join r.reservation booking
                join booking.vehicle v
                join v.category c
                group by year(i.issuedAt), month(i.issuedAt), c.id, c.name
                order by year(i.issuedAt) desc, month(i.issuedAt) desc, c.name, c.id
                """),

    USER_ACCOUNTS("from User order by fullName, id"),

    USER_FOR_EMAIL("from User u where u.email = :email"),

    USER_ID_FOR_EMAIL("select u.id from User u where u.email = :email"),

    USER_MANAGEMENT_LOCK("select id from schema_metadata where metadata_key = 'user_management_write_lock' for update"),

    VEHICLE_IDS("select id from Vehicle order by id"),

    VEHICLE_ID_FOR_PLATE("select id from Vehicle where licensePlate = :plate");

    private final String statement;
    QueryKey(String statement) { this.statement = statement; }
    String statement() { return statement; }
}
