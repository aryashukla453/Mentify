<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Mentor Dashboard"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">Mentor Dashboard</h1>
    <p class="lead">Welcome, <strong><c:out value="${currentUser.fullName}"/></strong>.</p>
    <div class="row g-4">
        <div class="col-md-6"><div class="card mentify-card h-100"><div class="card-body">
            <h2 class="h5">My mentor profile</h2>
            <c:choose>
                <c:when test="${empty profile}">
                    <p>Create your profile so mentees can discover you.</p>
                    <a class="btn btn-mentify" href="<c:url value='/mentor/profile/edit'/>">Create profile</a>
                </c:when>
                <c:otherwise>
                    <p class="mb-1"><c:out value="${profile.jobTitle}"/> &middot; <c:out value="${profile.company}"/></p>
                    <p><c:choose>
                        <c:when test="${profile.acceptingRequests}"><span class="badge text-bg-success">Available for mentorship</span></c:when>
                        <c:otherwise><span class="badge text-bg-secondary">Not accepting new mentees</span></c:otherwise>
                    </c:choose></p>
                    <p class="mb-1">Profile completeness</p>
                    <div class="progress mb-3"><div class="progress-bar" role="progressbar" style="width: ${profile.completeness}%"><c:out value="${profile.completeness}"/>%</div></div>
                    <a class="btn btn-mentify btn-sm" href="<c:url value='/mentor/profile'/>">View</a>
                    <a class="btn btn-outline-secondary btn-sm" href="<c:url value='/mentor/profile/edit'/>">Edit</a>
                </c:otherwise>
            </c:choose>
        </div></div></div>
        <div class="col-md-6"><div class="card mentify-card h-100"><div class="card-body">
            <h2 class="h5">Mentees and sessions</h2>
            <p>Pending mentorship requests: <strong><c:out value="${pendingRequests}"/></strong></p>
            <a class="btn btn-mentify btn-sm" href="<c:url value='/mentor/requests'/>">Requests</a>
            <a class="btn btn-outline-secondary btn-sm" href="<c:url value='/mentor/availability'/>">Availability</a>
            <a class="btn btn-outline-secondary btn-sm" href="<c:url value='/mentor/bookings'/>">Sessions</a>
        </div></div></div>
    </div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
