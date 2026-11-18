
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="description"
          content="Rentique — Intelligent Car Rental and Fleet Management Platform">

    <title>${param.pageTitle}</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/assets/css/rentique.css">
    <%-- Additional demo page styling; pageStylesheet is set by the internal vehicle-details view. --%>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/vehicle-details.css"
          media="${param.pageStylesheet eq 'vehicle-details.css' ? 'all' : 'not all'}">
</head>
<body>
