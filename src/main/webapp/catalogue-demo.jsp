<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<%--
    Rentique — Temporary Fleet Catalogue Demo

    Assignment 3: Fleet UI Foundation

    This page forwards requests to the catalogue view
    during frontend development.

    It does not implement:
    - Real vehicle retrieval
    - Reservation availability
    - Authentication
    - Database access

    Replace this temporary entry point when the
    shared Servlet routing is implemented.
--%>

<jsp:forward page="/WEB-INF/views/catalogue/vehicles.jsp" />
