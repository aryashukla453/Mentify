<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Include after: <c:set var="mentorCard" value="${...MentorProfileView...}" scope="request"/> --%>
<c:set var="m" value="${mentorCard}"/>
<div class="card h-100 mentor-card"><div class="card-body d-flex flex-column">
    <div class="d-flex align-items-center mb-2">
        <span class="avatar-circle me-3"><c:out value="${fn:substring(m.fullName, 0, 1)}"/></span>
        <div>
            <h3 class="h6 mb-0"><c:out value="${m.fullName}"/></h3>
            <small class="text-muted"><c:out value="${m.jobTitle}"/> &middot; <c:out value="${m.company}"/></small>
        </div>
    </div>
    <div class="mb-2">
        <c:if test="${not empty m.categoryName}"><span class="badge text-bg-primary"><c:out value="${m.categoryName}"/></span></c:if>
        <span class="badge text-bg-light border"><c:out value="${m.yearsExperience}"/> yrs experience</span>
        <c:choose>
            <c:when test="${m.acceptingRequests}"><span class="badge text-bg-success">Available for mentorship</span></c:when>
            <c:otherwise><span class="badge text-bg-secondary">Not accepting mentees</span></c:otherwise>
        </c:choose>
    </div>
    <div class="mb-3">
        <c:forEach var="sk" items="${m.skills}" end="5"><span class="badge skill-badge me-1 mb-1"><c:out value="${sk}"/></span></c:forEach>
        <c:if test="${fn:length(m.skills) > 6}"><small class="text-muted">+<c:out value="${fn:length(m.skills) - 6}"/> more</small></c:if>
    </div>
    <a class="btn btn-mentify btn-sm mt-auto align-self-start" href="<c:url value='/mentee/mentors/${m.id}'/>">View profile</a>
</div></div>
