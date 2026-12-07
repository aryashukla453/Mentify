<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Mentee Dashboard"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">Mentee Dashboard</h1>
    <p class="lead">Welcome, <strong><c:out value="${currentUser.fullName}"/></strong>.</p>

    <div class="row g-4 mb-4">
        <div class="col-md-6"><div class="card mentify-card h-100"><div class="card-body">
            <h2 class="h5">My profile</h2>
            <c:choose>
                <c:when test="${empty profile}">
                    <p>You have not created your profile yet.</p>
                    <a class="btn btn-mentify" href="<c:url value='/mentee/profile/edit'/>">Create profile</a>
                </c:when>
                <c:otherwise>
                    <p class="mb-1">Profile completeness</p>
                    <div class="progress mb-3"><div class="progress-bar" role="progressbar" style="width: ${profile.completeness}%"><c:out value="${profile.completeness}"/>%</div></div>
                    <a class="btn btn-mentify btn-sm" href="<c:url value='/mentee/profile'/>">View</a>
                    <a class="btn btn-outline-secondary btn-sm" href="<c:url value='/mentee/profile/edit'/>">Edit</a>
                </c:otherwise>
            </c:choose>
        </div></div></div>
        <div class="col-md-6"><div class="card mentify-card h-100"><div class="card-body">
            <h2 class="h5">Find a mentor</h2>
            <p>Search by name, expertise, skills and experience.</p>
            <a class="btn btn-mentify" href="<c:url value='/mentee/mentors'/>">Browse mentors</a>
            <a class="btn btn-outline-secondary" href="<c:url value='/mentee/connections'/>">My requests</a>
            <a class="btn btn-outline-secondary" href="<c:url value='/mentee/bookings'/>">My sessions</a>
        </div></div></div>
    </div>

    <div class="d-flex justify-content-between align-items-center mb-3">
        <h2 class="h4 text-mentify mb-0">Recommended for you</h2>
        <a href="<c:url value='/mentee/recommendations'/>">See all</a>
    </div>
    <jsp:include page="/WEB-INF/jsp/fragments/recommendation-list.jsp"/>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
