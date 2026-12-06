<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="ma.uir.awd.entity.Equipment" %>
<%@ include file="../admin-values.jspf" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Equipment | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>
<%
Equipment item = (Equipment) request.getAttribute("item");
boolean submitted = Boolean.TRUE.equals(request.getAttribute("submitted"));
Long id = item == null ? (Long) request.getAttribute("editId") : item.getId();
String name = submitted ? request.getParameter("name") : item == null ? "" : item.getName();
String price = submitted ? request.getParameter("dailyPrice")
        : item == null ? "" : item.getDailyPrice().toPlainString();
String kind = submitted ? request.getParameter("kind")
        : item == null ? "PHYSICAL" : item.getKind().name();
%>
<main id="main-content" class="section">
    <div class="container">
        <h1><%= id == null ? "Add" : "Edit" %> equipment</h1>
        <p><a href="<%= route %>">Back to equipment</a></p>
        <% if (error != null) { %>
            <p role="alert"><%= html(error) %></p>
        <% } %>
        <form method="post" action="<%= route %>" class="card card-body">
            <input type="hidden" name="_csrf" value="<%= csrf %>">
            <input type="hidden" name="action" value="<%= id == null ? "create" : "update" %>">
            <% if (id != null) { %>
                <input type="hidden" name="id" value="<%= id %>">
            <% } %>
            <div class="form-group">
                <label for="name">Name</label>
                <input id="name" name="name" required maxlength="100" value="<%= html(name) %>">
            </div>

            <div class="form-group">
                <label for="dailyPrice">Daily price</label>
                <input id="dailyPrice" name="dailyPrice" inputmode="decimal" required value="<%= html(price) %>">
            </div>
            <div class="form-group">
                <label for="kind">Equipment kind</label>
                <select id="kind" name="kind" required>
                    <option value="">Select a kind</option>
                    <option value="PHYSICAL" <%= "PHYSICAL".equals(kind) ? "selected" : "" %>>Physical</option>
                    <option value="SERVICE" <%= "SERVICE".equals(kind) ? "selected" : "" %>>Service</option>
                </select>
            </div>
            <button class="btn btn-primary" type="submit">Save equipment</button>
        </form>
    </div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
