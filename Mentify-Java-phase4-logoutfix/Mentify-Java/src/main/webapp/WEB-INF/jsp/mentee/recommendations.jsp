<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Recommended Mentors"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">Recommended mentors</h1>
    <p class="text-muted">Ranked with a transparent, rule-based score (skills, interests, expertise and experience). This is not artificial intelligence: every point can be traced to your profile.</p>
    <jsp:include page="/WEB-INF/jsp/fragments/recommendation-list.jsp"/>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
