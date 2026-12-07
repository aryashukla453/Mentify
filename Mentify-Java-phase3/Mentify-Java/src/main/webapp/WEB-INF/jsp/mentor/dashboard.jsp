<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Mentor Dashboard"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">Mentor Dashboard</h1>
    <p class="lead">Welcome, <strong><c:out value="${currentUser.fullName}"/></strong>.</p>
    <div class="alert alert-info">Login and role-based access are working. Profile, availability and session requests arrive in the next phases.</div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
