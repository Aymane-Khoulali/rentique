# Rentique — Fleet UI/UX Design Plan

> Design-stage reference. See the [technical report](../technical-report.md) for the implemented application.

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

### Approved Route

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

### Approved Route

GET /vehicles/details?id={vehicleId}

The VehicleDetailsServlet is mapped to `/vehicles/details`.
The vehicle ID is supplied through the `id` query parameter.
The Servlet validates the ID before calling the Métier layer.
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

### Approved Routes

- GET /admin/vehicles
- GET /admin/vehicles/new
- POST /admin/vehicles
- GET /admin/vehicles/edit?id={vehicleId}
- POST /admin/vehicles/update
- POST /admin/vehicles/deactivate
- POST /admin/vehicles/reactivate

Authorized agents can use equivalent list/create/edit/update routes under `/agent/vehicles`.
Only administrators may deactivate or reactivate vehicles and manage categories.
The authorization layer enforces operation-level permissions.

All state-changing operations must use POST and enforce CSRF protection.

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

Categories referenced by vehicles must not be physically deleted.
Administrative deactivation is the preferred lifecycle operation,
subject to the finalized shared schema.

## 7. Maintenance Management

### Approved Route Plan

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

### Approved Route Plan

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
- Extra kind: PHYSICAL or SERVICE

Only active extras appear as selectable options in
the customer reservation workflow.

Equipment selection and price snapshots belong to
the shared reservation module.

V1 intentionally does not track physical stock; extras are classified as PHYSICAL or SERVICE in the shared schema.

## 9. Forecasting Dashboard UI

### Purpose

Display the demand predictions produced by Aymane's
shared forecasting model.

This module owns the dashboard presentation,
not model training or inference implementation.

### Approved Route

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

### Approved Forecasting Service Contract

The dashboard uses a shared forecasting service implemented in
the Métier layer. ForecastDashboardServlet is responsible only
for retrieving results, handling authorized actions, and
forwarding data to the JSP.

#### ForecastService Operations

- getLatestForecast(): Returns the latest valid forecast.
- getModelMetrics(): Returns evaluation results for the
  currently deployed model.
- getModelStatus(): Returns model availability, version,
  training timestamp, and last training outcome.
- retrainModel(): Triggers administrator-authorized model
  retraining and evaluation.

#### Forecast Data Structure

Each forecast record contains:

- Vehicle category ID and display name
- Forecast week start date (Monday)
- Predicted rental starts
- Forecast generation timestamp
- Model version

The initial forecast horizon is four upcoming weeks.

#### Model Evaluation Data

The service exposes:

- Algorithm name
- Model version
- Training data period
- Test data period
- MAE
- RMSE
- Baseline MAE
- Baseline RMSE

Evaluation must use a chronological train/test split.

#### Administrator Retraining

- GET /admin/forecasting displays forecasts and model metrics.
- The dashboard also shows the most recent retraining outcome and the timestamp of the currently active model.
- POST /admin/forecasting/retrain requests model retraining.
- Retraining requires the ADMIN role and CSRF protection.
- The model is evaluated before being activated.
- Failed retraining must not replace the previously valid model.
- The interface displays training success or failure clearly.
- Retraining must not occur automatically on every dashboard request.

#### Pricing Recommendations

- Pricing suggestions are generated through deterministic
  business rules using forecast demand.
- Pricing recommendations are not presented as a separate
  machine-learning model.
- Suggested adjustments must include a clear explanation.
- Suggestions must not automatically modify agreed rental prices.

#### Missing Model Handling

- If no valid model exists, display an informative empty state.
- Do not fabricate forecast values or evaluation metrics.
- If a valid previous model exists after a failed retraining
  attempt, continue displaying its forecasts.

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

## 12. Shared Servlet Routing Conventions

- All routes are relative to the Rentique application context path (e.g., `/rentique`).
- Path parameters are not required for V1: use validated query parameters for entity IDs.
- POST requests must include authenticated session, role authorization, and CSRF validation before mutating state.
- Public catalogue routes begin with `/vehicles`.
- Administrator routes begin with `/admin`.
- Agent routes begin with `/agent`.
- Vehicle details use query parameters for identifiers.
- GET requests display pages or retrieve information.
- POST requests perform state-changing operations.
- Protected routes require server-side authorization.
- State-changing forms must include CSRF protection.
- Servlets delegate validation and business operations to Métier services.
- JSP files remain under `/WEB-INF/views/` and are accessed through Servlet forwarding.
- Servlet and JSP code must not directly manage Hibernate sessions.

## 13. Planned Servlet/JSP Mapping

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

## 14. Initial Layout Descriptions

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

## 15. Error and Empty States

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

## 16. UI Decisions and Pending Implementation Details

1. Approved: Public catalogue browsing, authenticated reservation submission.
2. Approved: Query-parameter entity details and `/admin`, `/agent`, `/vehicles` route namespaces.
3. Confirm image storage and upload strategy.
4. Approved: Separate Vehicle.active flag.
5. Approved: Deactivate referenced categories; no physical deletion of referenced records.
6. Approved: Reject conflicting maintenance; resolve reservations separately.
7. Approved design contract: ForecastService supplies weekly predictions, metrics and status; final Java DTOs pending.
8. Confirm the charting library and frontend asset policy.
9. Confirm the shared authentication and navigation components.

Remaining open implementation choices: image storage, charts/assets, and shared authentication/navigation components. Policies above are approved.

## 17. Implementation Boundaries

This assignment contains design documentation only.

Do not:
- Implement Hibernate entities
- Create MySQL tables
- Modify shared schema documents
- Change Maven configuration
- Implement reservation availability logic
- Implement forecasting model training
- Merge changes into `main` without a reviewed pull request

Architecture review is complete at the documentation level. Coding begins after the shared schema, migration sequence, and Java contracts are confirmed.
