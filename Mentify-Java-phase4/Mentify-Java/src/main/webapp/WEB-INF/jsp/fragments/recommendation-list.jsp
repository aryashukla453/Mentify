<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Expects ${recommendations} (RecommendationResult). Used by the dashboard (top 3) and the recommendations page. --%>
<c:choose>
    <c:when test="${not recommendations.profileExists}">
        <div class="alert alert-warning">Create your profile first so we can recommend mentors.
            <a href="<c:url value='/mentee/profile/edit'/>">Create profile</a></div>
    </c:when>
    <c:when test="${not recommendations.readyForMatching}">
        <div class="alert alert-warning">Add at least your skills, interests, target field or department to your profile to get recommendations.
            <a href="<c:url value='/mentee/profile/edit'/>">Edit profile</a></div>
    </c:when>
    <c:otherwise>
        <c:if test="${not empty recommendations.notScored}">
            <div class="alert alert-info small mb-3">Not scored because the information is missing (the other criteria are re-weighted to 100%):
                <ul class="mb-0"><c:forEach var="n" items="${recommendations.notScored}"><li><c:out value="${n}"/></li></c:forEach></ul>
            </div>
        </c:if>
        <c:if test="${empty recommendations.items}">
            <div class="alert alert-info">No mentors are available for mentorship right now.</div>
        </c:if>
        <div class="row g-4">
        <c:forEach var="rec" items="${recommendations.items}">
            <div class="col-lg-4 col-md-6"><div class="card h-100 mentor-card"><div class="card-body d-flex flex-column">
                <div class="d-flex align-items-center mb-2">
                    <span class="avatar-circle me-3"><c:out value="${fn:substring(rec.mentor.fullName, 0, 1)}"/></span>
                    <div class="flex-grow-1">
                        <h3 class="h6 mb-0"><c:out value="${rec.mentor.fullName}"/></h3>
                        <small class="text-muted"><c:out value="${rec.mentor.jobTitle}"/> &middot; <c:out value="${rec.mentor.company}"/></small>
                    </div>
                    <span class="badge match-badge"><c:out value="${rec.percentage}"/>%</span>
                </div>
                <div class="progress mb-3" role="progressbar" aria-label="Match score"><div class="progress-bar" style="width: ${rec.percentage}%"></div></div>
                <ul class="small ps-3">
                    <c:forEach var="reason" items="${rec.reasons}"><li><c:out value="${reason}"/></li></c:forEach>
                </ul>
                <details class="small mb-3"><summary>How was this scored?</summary>
                    <ul class="mb-0"><c:forEach var="line" items="${rec.breakdown}"><li><c:out value="${line}"/></li></c:forEach></ul>
                </details>
                <a class="btn btn-mentify btn-sm mt-auto align-self-start" href="<c:url value='/mentee/mentors/${rec.mentor.id}'/>">View profile</a>
            </div></div></div>
        </c:forEach>
        </div>
    </c:otherwise>
</c:choose>
