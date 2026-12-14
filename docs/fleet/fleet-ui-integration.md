
# Rentique — Fleet UI Foundation Integration Notes

> Historical UI review. The temporary JSP entry points described below were
> removed from the deployable application. Use `/vehicles` for the public
> catalogue and `/admin/vehicles` for authenticated fleet administration.

## 1. Overview

This document describes the frontend foundation implemented
during Rentique Assignment 3.

Development branch: `feat/fleet-ui-foundation`

The implementation follows Rentique's Luxury & Minimalist
visual identity and the existing JEE architecture.

The current interface is demonstration-oriented.
Database-backed fleet operations, authentication, and
reservation availability are not implemented in this branch.

## 2. Implemented JSP Components

### Shared Layout

Location:
`src/main/webapp/WEB-INF/views/shared/`

- `header.jspf` — HTML document setup, metadata, dynamic title,
  and shared stylesheet reference.
- `navigation.jspf` — Rentique branding, public links,
  and mobile navigation structure.
- `footer.jspf` — Shared footer and JavaScript loading.

These fragments are reused by the demonstration pages.

### Customer Interfaces

Location:
`src/main/webapp/WEB-INF/views/catalogue/`

- `vehicles.jsp` — Responsive vehicle catalogue with four
  sample vehicles and client-side filtering controls.
- `vehicle-details.jsp` — Sample Mercedes-Benz E-Class page
  containing specifications, rental dates, and
  unverified availability messaging.

### Administrator Interfaces

Location:
`src/main/webapp/WEB-INF/views/admin/vehicles/`

- `list.jsp` — Fleet summary cards and sample vehicle table.
- `form.jsp` — Vehicle creation demonstration form with
  frontend-only input validation.

## 3. Styling and JavaScript

### Stylesheets

Location:
`src/main/webapp/assets/css/`

- `rentique.css` — Shared Luxury & Minimalist design system
  and vehicle catalogue styling.
- `vehicle-details.css` — Vehicle details layout.
- `admin-fleet.css` — Fleet management layout and table.
- `admin-vehicle-form.css` — Administrator vehicle form.

The visual identity uses:

- Ivory: `#F8F7F4`
- Charcoal: `#202124`
- Champagne gold: `#C6A972`
- White: `#FFFFFF`

### JavaScript

Location:
`src/main/webapp/assets/js/`

- `rentique.js` — Mobile navigation behavior.
- `catalogue.js` — Client-side sample vehicle filtering.
- `vehicle-details.js` — Rental date ordering validation.
- `admin-vehicle-form.js` — Frontend vehicle input validation.

JavaScript does not access MySQL, Hibernate, or the
shared business services.

## 4. Temporary Demonstration Entry Points

The following JSP files are located directly under
`src/main/webapp/`:

| Demo Entry Point | Internal JSP |
|---|---|
| catalogue-demo.jsp | catalogue/vehicles.jsp |
| vehicle-details-demo.jsp | catalogue/vehicle-details.jsp |
| admin-vehicles-demo.jsp | admin/vehicles/list.jsp |
| admin-vehicle-form-demo.jsp | admin/vehicles/form.jsp |

These files forward requests to JSP views under `WEB-INF`.

They are temporary development entry points and are
not final Servlet routes.

IMPORTANT:

The administrator demonstration pages are publicly
accessible in the current development build.

They contain sample data and do not perform privileged
database actions.

They must be removed or protected before production release.

## 5. Backend Integration Dependencies

### Vehicle Catalogue

The shared backend must provide:

- A vehicle listing service.
- Category, fuel, gearbox, and price filters.
- Active vehicle/category visibility.
- Vehicle photo paths.
- Vehicle detail retrieval.
- Date-based availability from the reservation service.

Current JavaScript filters only the four demonstration cards.

### Vehicle Details

Required integration:

- Vehicle lookup by identifier.
- Vehicle specifications and pricing.
- Shared reservation availability checks.
- Agency-local date handling.
- Authenticated reservation workflow.

The interface currently validates date ordering only.

It never confirms real availability or creates bookings.

### Administrator Fleet Management

Required integration:

- Shared authentication and role authorization.
- Vehicle DAO and service implementation.
- Real fleet summary queries.
- Vehicle operational status retrieval.
- Administrative activation state.
- Approved vehicle editing/deactivation operations.

ADMIN and AGENT users may create/edit vehicle records
according to the approved architecture.

Administrative vehicle deactivation remains ADMIN-only.

### Vehicle Form

Required integration:

- Java VehicleValidator.
- VehicleService implementation.
- VehicleCategoryService and category retrieval.
- Database-backed licence plate uniqueness.
- Server-side validation.
- Authorization and error handling.
- Approved photo storage strategy.

Frontend validation must never replace backend validation.

Vehicle operational status changes must respect
the shared rental and maintenance lifecycle rules.

## 6. Reservation and Availability Boundaries

The Fleet UI does not implement:

- Reservation creation.
- Vehicle allocation.
- Reservation conflict detection.
- Maintenance conflict checks.
- Transaction locking.
- Invoice calculations.

These responsibilities remain with the approved
shared Métier and persistence layers.

Date validation does not prove availability.

## 7. Testing and Demonstration

The project has been demonstrated using:

- Java 17
- Maven WAR packaging
- Apache Tomcat 9
- Safari browser

The demonstration includes:

- Shared JSP layout rendering.
- Responsive catalogue cards.
- Client-side catalogue filtering.
- Empty catalogue result state.
- Vehicle details presentation.
- Rental date validation.
- Disabled booking action.
- Administrator fleet table.
- Vehicle form validation.
- Responsive mobile layouts.

Test evidence is stored under:

`docs/evidence/fleet-ui/`

35 screenshots were present during the Assignment 3
evidence inventory.

The screenshots cover desktop layouts, filtering,
date validation, form validation, and mobile views.

These are manual UI demonstrations, not automated
end-to-end or backend integration tests.

## 8. Known Limitations

1. Vehicle data and prices are temporary demonstration values.
2. Catalogue filtering operates only on rendered sample cards.
3. Vehicle photos are currently visual placeholders.
4. Live reservation availability is unavailable.
5. Booking actions are disabled.
6. Administrator forms do not persist changes.
7. Licence plate uniqueness is not checked against MySQL.
8. Administrator demonstration routes are not access-controlled.
9. Final Servlet routing is pending backend integration.
10. Automated frontend/browser tests are not yet configured.

## 9. Remaining Integration Tasks

Before production-ready fleet functionality:

1. Replace demo entry points with authorized Servlet routes.
2. Connect catalogue data to the VehicleService/DAO layers.
3. Connect vehicle details to backend retrieval.
4. Integrate the shared reservation availability service.
5. Connect the administrator vehicle form to the Métier layer.
6. Enforce ADMIN/AGENT authorization.
7. Integrate backend validation and persistence errors.
8. Implement an approved vehicle photo storage mechanism.
9. Replace sample dashboard statistics with real queries.
10. Add automated frontend and integration testing.
11. Remove development-only public administrator routes.
12. Confirm final production deployment behavior.

## 10. Assignment Boundaries

Assignment 3 does not modify:

- Hibernate entity mappings.
- DAO implementations.
- Database migrations.
- Maven configuration.
- Authentication services.
- Reservation business logic.
- Billing calculations.
- Forecasting model logic.

The Fleet UI Foundation is ready for architecture review
and future backend integration.

## Scriptlet-free integration review

The Assignment 3 JSP review removes Java scriptlets and uses standard JSP
expression language for the web application context path. Page titles are
passed as fixed parameters by internal JSP includes, not received from
untrusted user input. The shared footer year is refreshed by client-side JS.

For **local UI demonstrations only**, navigation to the sample catalogue and
vehicle details page uses the existing `*-demo.jsp` entry points. Sign-in is
shown as unavailable until the authentication workflow is implemented.
Sample vehicle detail links all lead to the one illustrative Mercedes-Benz
E-Class page; they are not data-backed vehicle detail links.

Administrator demo entry pages remain accessible without authentication and
must be removed or access-controlled before any shared or production-style
deployment. This review does not provide security controls, real persistence,
or reservation availability. Keep demo builds local only.
