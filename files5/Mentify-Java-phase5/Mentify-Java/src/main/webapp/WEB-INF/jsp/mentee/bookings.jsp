<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="My Sessions"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <div class="d-flex justify-content-between align-items-center mb-3">
        <h1 class="h3 text-mentify mb-0">My sessions</h1>
        <a class="btn btn-outline-secondary" href="<c:url value='/mentee/connections'/>">My mentorship requests</a>
    </div>
    <p class="text-muted">A session starts as REQUESTED and becomes CONFIRMED when the mentor accepts it. Book new sessions from an accepted mentor's profile.</p>
    <jsp:include page="/WEB-INF/jsp/fragments/booking-list.jsp"><jsp:param name="role" value="mentee"/></jsp:include>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
