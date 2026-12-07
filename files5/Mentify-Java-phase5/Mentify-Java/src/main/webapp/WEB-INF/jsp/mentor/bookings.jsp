<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Session Requests"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">Sessions</h1>
    <p class="text-muted">Confirm or reject requested sessions. After a confirmed session has ended you can mark it as completed.</p>
    <jsp:include page="/WEB-INF/jsp/fragments/booking-list.jsp"><jsp:param name="role" value="mentor"/></jsp:include>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
