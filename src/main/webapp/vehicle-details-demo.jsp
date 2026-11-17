<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<%--
    RENTIQUE — Temporary Vehicle Details Demo
    Assignment 3: Fleet UI Foundation

    Demonstration page for the Mercedes-Benz E-Class.

    This page:
    - Forwards requests to the vehicle details JSP.
    - Uses temporary sample vehicle information.
    - Does not access Hibernate or MySQL.
    - Does not check actual vehicle availability.
    - Does not create reservations.

    Replace this entry point when the shared
    vehicle-details Servlet is implemented.
--%>

<jsp:forward page="/WEB-INF/views/catalogue/vehicle-details.jsp" />
