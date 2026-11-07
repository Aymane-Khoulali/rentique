# Rentique — Fleet UI/UX Design Plan

## 1. Purpose

This document defines the proposed user interface, navigation,
Servlet/JSP screens, and frontend behavior for Rentique's fleet modules.

Covered modules:
- Vehicle and category management
- Maintenance management
- Optional equipment management
- Customer-facing vehicle catalogue
- Forecasting dashboard interface

The design respects the shared Rentique architecture:
Model → DAO → Métier → Web.

This document describes planned functionality only.
No implementation or shared architecture changes are introduced.

## 2. Visual Identity

### Design Direction

Luxury & Minimalist.

Rentique should combine the elegance of a premium car-rental
brand with the usability of a professional fleet-management system.

The design should remain accessible, responsive, and consistent.

### Color Palette

| Purpose | Color | HEX |
|---|---|---|
| Main background | Warm ivory | #F8F7F4 |
| Primary text | Charcoal | #202124 |
| Accent | Champagne gold | #C6A972 |
| Card background | White | #FFFFFF |
| Secondary text | Slate gray | #6B7280 |
| Error | Deep red | #B42318 |
| Success | Forest green | #237A57 |

Gold is used sparingly for accents, highlights, and primary actions.

Success, warning, and error states must not rely on color alone.

### Typography

Proposed fonts:
- Headings: Playfair Display or Georgia
- Body: Inter or system sans-serif

Headings should feel elegant without sacrificing readability.

### UI Principles

- Generous whitespace
- High-quality vehicle photography
- Consistent spacing and alignment
- Minimal visual clutter
- Clear primary actions
- Readable forms and validation messages
- Responsive layouts
- Accessible keyboard navigation

## 3. Navigation Structure

### Public / Customer Navigation

Home
  → Vehicle Catalogue
    → Vehicle Details
      → Rental Dates
        → Reservation Workflow

The reservation workflow belongs to the shared reservation module.

### Administrator Navigation

Dashboard
  → Vehicles
  → Vehicle Categories
  → Maintenance Overview
  → Optional Equipment
  → Forecasting Dashboard

### Agent Navigation

Agent Dashboard
  → Fleet Overview
  → Vehicle Details
  → Maintenance Scheduling
  → Maintenance History

Navigation items must respect the authenticated user's role.

## 4. Customer Vehicle Catalogue

### Proposed Route

GET /vehicles

### Proposed Servlet

VehicleCatalogueServlet

### Proposed JSP

/WEB-INF/views/catalogue/vehicles.jsp

### Page Structure

1. Public navigation bar
2. Page heading and introductory text
3. Pickup and return date selection
4. Vehicle filtering controls
5. Vehicle cards
6. Availability feedback
7. Empty-results state
8. Footer

### Vehicle Cards

Each card displays:

- Vehicle photo or placeholder
- Brand and model
- Vehicle category
- Daily rental price in MAD
- Fuel type
- Gearbox
- Number of seats
- Availability indicator when dates are supplied
- View Details button

### Filters

Supported filters:

- Vehicle category
- Fuel type
- Gearbox
- Minimum daily price
- Maximum daily price

Filters should be combinable.

A Reset Filters action restores default catalogue results.

Invalid price ranges must display a validation message.

### Availability Presentation

Before selecting rental dates:

"Select rental dates to check availability."

After selecting valid dates:

- Available for selected dates
- Unavailable for selected dates
- Availability could not be verified

Availability is obtained from the shared reservation business service.

The catalogue must not implement a competing conflict algorithm.

Availability is provisional until reservation confirmation succeeds.

## 5. Vehicle Details Page

### Proposed Route

GET /vehicles/{id}

The final route format must be validated against Tomcat 9 Servlet routing.

### Proposed Servlet

VehicleDetailsServlet

### Proposed JSP

/WEB-INF/views/catalogue/vehicle-details.jsp

### Page Content

- Large vehicle photograph
- Brand and model
- Category
- Daily rental rate
- Fuel type
- Gearbox
- Seats
- Vehicle specifications
- Pickup and return date selection
- Availability feedback
- Reservation action

### User Experience

The primary reservation button should be clearly visible.

If dates are missing, the interface asks the user to select them.

If the vehicle is unavailable, the reservation action is disabled
and the user receives a clear explanation.

The final booking action delegates to the shared reservation workflow.

## 6. Administrator Vehicle Management

### Proposed Routes

GET /admin/vehicles
GET /admin/vehicles/new
POST /admin/vehicles
GET /admin/vehicles/edit
POST /admin/vehicles/update

These routes are provisional and must align with the shared
Servlet conventions before implementation.

### Proposed Servlets

AdminVehicleServlet
AdminVehicleFormServlet

### Proposed JSPs

/WEB-INF/views/admin/vehicles/list.jsp
/WEB-INF/views/admin/vehicles/form.jsp

### Vehicle List

Display a searchable table containing:

- Vehicle ID
- Brand and model
- Licence plate
- Category
- Daily rate
- Mileage
- Operational status
- Administrative activation status, if approved
- Edit action
- Deactivate action, if approved

### Vehicle Form

Fields:

- Brand
- Model
- Licence plate
- Category
- Fuel type
- Gearbox
- Seats
- Daily rate
- Mileage
- Photo path or approved image-upload mechanism
- Operational status

The form should display field-specific validation errors.

### Vehicle Categories

Proposed screen:

/WEB-INF/views/admin/categories/list.jsp

Features:

- View categories
- Create category
- Edit category
- Validate unique names
- Prevent unsafe deletion

Category deletion policy requires architecture approval.

## 7. Maintenance Management

### Proposed Routes

GET /agent/maintenance
GET /agent/maintenance/new
POST /agent/maintenance
GET /agent/vehicles/maintenance-history

### Proposed Servlet

MaintenanceServlet

### Proposed JSPs

/WEB-INF/views/agent/maintenance/list.jsp
/WEB-INF/views/agent/maintenance/form.jsp
/WEB-INF/views/agent/maintenance/history.jsp

### Maintenance Form

Fields:

- Vehicle selection
- Maintenance type
- Start date and time
- End date and time
- Mileage
- Cost in MAD
- Notes

### Maintenance History

Display:

- Vehicle identification
- Maintenance type
- Start and end dates
- Mileage
- Cost
- Notes

Records should appear in reverse chronological order by default.

### Conflict Feedback

When maintenance conflicts with an existing reservation:

"Maintenance cannot be scheduled for this period because
the vehicle has an existing booking."

No automatic cancellation or rescheduling should occur.

The final conflict-resolution workflow requires agreement
with the technical lead.

## 8. Optional Equipment Management

### Proposed Routes

GET /admin/equipment
GET /admin/equipment/new
POST /admin/equipment
POST /admin/equipment/update

### Proposed Servlet

EquipmentServlet

### Proposed JSPs

/WEB-INF/views/admin/equipment/list.jsp
/WEB-INF/views/admin/equipment/form.jsp

### Equipment List

Display:

- Equipment name
- Daily price
- Active/inactive status
- Edit action
- Activate/deactivate action

### Equipment Form

Fields:

- Name
- Daily price
- Active status

Only active extras appear as selectable options in
the customer reservation workflow.

Equipment selection and price snapshots belong to
the shared reservation module.

Stock tracking is not assumed in this first design.

## 9. Forecasting Dashboard UI

### Purpose

Display the demand predictions produced by Aymane's
shared forecasting model.

This module owns the dashboard presentation,
not model training or inference implementation.

### Proposed Route

GET /admin/forecasting

### Proposed Servlet

ForecastDashboardServlet

### Proposed JSP

/WEB-INF/views/admin/forecasting/dashboard.jsp

### Dashboard Components

1. Summary cards:
   - Forecast horizon
   - Forecasted rental starts
   - Model version
   - Last forecast generation date

2. Weekly demand chart:
   - Horizontal axis: upcoming weeks
   - Vertical axis: predicted rental starts
   - Separate series for vehicle categories

3. Category comparison chart:
   - Predicted demand by category
   - Selected forecast week

4. Model information panel:
   - Algorithm
   - MAE
   - RMSE
   - Baseline comparison
   - Training period

5. Optional pricing recommendation panel:
   - Category
   - Demand forecast
   - Rule-based suggested price adjustment
   - Explanation and disclaimer

### Data Presentation Rules

- Forecasts must be labelled as predictions.
- Actual rental counts must be distinguished from forecasts.
- Chart weeks begin on Monday.
- Initial forecast horizon is four weeks.
- The dashboard consumes existing forecast service outputs.
- The UI must work when no trained model is available.
- Failed training must not remove previously valid results.

### Empty State

"No forecast is currently available."

The dashboard must not display invented prediction values.

## 10. Responsive Design

### Desktop

- Horizontal navigation
- Multi-column vehicle cards
- Sidebar or horizontal filter panel
- Full fleet-management tables
- Spacious dashboard charts

### Tablet

- Reduced vehicle-card columns
- Collapsible filtering area
- Responsive charts
- Compact navigation

### Mobile

- Single-column vehicle cards
- Collapsible navigation
- Stacked forms
- Accessible date selection
- Scrollable data tables where necessary
- Charts adapted to narrow screens

## 11. Accessibility

- Every form input has an associated label.
- Keyboard users can reach interactive controls.
- Focus indicators remain visible.
- Error messages explain how to correct invalid input.
- Vehicle images include meaningful alternative text.
- Text contrast must remain readable.
- Availability indicators include text, not only colors.
- Charts should include accessible summaries or data tables.
- Important messages must not depend solely on animations.

## 12. Planned Servlet/JSP Mapping

| Screen | Servlet | JSP |
|---|---|---|
| Customer catalogue | VehicleCatalogueServlet | catalogue/vehicles.jsp |
| Vehicle details | VehicleDetailsServlet | catalogue/vehicle-details.jsp |
| Admin vehicle list | AdminVehicleServlet | admin/vehicles/list.jsp |
| Admin vehicle form | AdminVehicleFormServlet | admin/vehicles/form.jsp |
| Category management | VehicleCategoryServlet | admin/categories/list.jsp |
| Maintenance | MaintenanceServlet | agent/maintenance/list.jsp |
| Maintenance form | MaintenanceServlet | agent/maintenance/form.jsp |
| Maintenance history | MaintenanceServlet | agent/maintenance/history.jsp |
| Equipment management | EquipmentServlet | admin/equipment/list.jsp |
| Equipment form | EquipmentServlet | admin/equipment/form.jsp |
| Forecasting dashboard | ForecastDashboardServlet | admin/forecasting/dashboard.jsp |

All JSP paths are relative to /WEB-INF/views/.

Controllers must delegate business operations to Métier services.

JSP pages must not access Hibernate directly.

## 13. Initial Layout Descriptions

### Customer Catalogue

Header:
- Rentique logo
- Vehicles navigation
- Login/account navigation

Hero:
- Elegant heading
- Short description
- Rental date selector

Main content:
- Filter panel
- Responsive grid of vehicle cards

Footer:
- Brand information
- Navigation links

### Administrator Fleet Dashboard

Header:
- Dashboard title
- Account controls

Sidebar:
- Vehicles
- Categories
- Maintenance
- Equipment
- Forecasting

Main content:
- Fleet summary cards
- Vehicle-management table
- Quick actions

### Forecasting Dashboard

Header:
- Forecasting title
- Model status indicator

Main content:
- Forecast summary cards
- Weekly demand line chart
- Category comparison chart
- Model information panel

## 14. Error and Empty States

The interface must handle:

- No vehicles in the catalogue
- No results matching filters
- Missing vehicle photos
- Invalid date ranges
- Vehicle not found
- Vehicle deactivated
- Maintenance scheduling conflicts
- Missing maintenance history
- No active optional equipment
- No trained forecasting model
- Forecast service unavailable
- Unauthorized access
- Unexpected server errors

Errors must be understandable without exposing internal exceptions.

## 15. Open UI Decisions

1. Confirm the final public catalogue access policy.
2. Confirm shared Servlet URL conventions.
3. Confirm image storage and upload strategy.
4. Confirm vehicle administrative deactivation representation.
5. Confirm category deletion policy.
6. Confirm maintenance conflict-resolution workflow.
7. Confirm how forecasting results are exposed to the UI.
8. Confirm the charting library and frontend asset policy.
9. Confirm the shared authentication and navigation components.

These decisions will be reviewed before implementation.

## 16. Implementation Boundaries

This assignment contains design documentation only.

Do not:
- Implement Hibernate entities
- Create MySQL tables
- Modify shared schema documents
- Change Maven configuration
- Implement reservation availability logic
- Implement forecasting model training
- Merge the fleet-design branch into main

The next phase begins only after joint architecture review.