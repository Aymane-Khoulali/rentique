<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<%--
    RENTIQUE — Temporary Add Vehicle Form Demo
    Assignment 3: Fleet UI Foundation

    This page forwards requests to the demonstration
    vehicle form inside WEB-INF.

    IMPORTANT:
    - No authentication or authorization is implemented.
    - No database or Hibernate operations occur.
    - No vehicle information is saved.
    - Frontend validation is demonstration-only.

    Remove or protect this public demo entry point
    before production deployment.
--%>

<jsp:forward page="/WEB-INF/views/admin/vehicles/form.jsp" />
