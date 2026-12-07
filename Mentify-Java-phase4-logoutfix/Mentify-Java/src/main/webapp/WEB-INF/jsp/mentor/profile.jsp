<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="My Mentor Profile"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <div class="d-flex justify-content-between align-items-start flex-wrap mb-3">
        <div>
            <h1 class="h3 text-mentify mb-1"><c:out value="${profile.fullName}"/></h1>
            <p class="text-muted mb-0"><c:out value="${profile.jobTitle}"/> &middot; <c:out value="${profile.company}"/></p>
        </div>
        <a class="btn btn-mentify" href="<c:url value='/mentor/profile/edit'/>">Edit profile</a>
    </div>
    <div class="row g-4">
        <div class="col-lg-8">
            <div class="card mentify-card mb-4"><div class="card-body">
                <h2 class="h5">About</h2>
                <p class="pre-line mb-0"><c:out value="${empty profile.bio ? 'No biography added yet.' : profile.bio}"/></p>
            </div></div>
            <div class="card mentify-card"><div class="card-body">
                <h2 class="h5">Skills</h2>
                <c:forEach var="sk" items="${profile.skills}"><span class="badge skill-badge me-1 mb-1"><c:out value="${sk}"/></span></c:forEach>
            </div></div>
        </div>
        <div class="col-lg-4">
            <div class="card mentify-card"><div class="card-body">
                <h2 class="h5">Details</h2>
                <dl class="mb-0">
                    <dt>Status</dt>
                    <dd><c:choose>
                        <c:when test="${profile.acceptingRequests}"><span class="badge text-bg-success">Available for mentorship</span></c:when>
                        <c:otherwise><span class="badge text-bg-secondary">Not accepting new mentees</span></c:otherwise>
                    </c:choose></dd>
                    <dt>Area of expertise</dt><dd><c:out value="${empty profile.categoryName ? '-' : profile.categoryName}"/></dd>
                    <dt>Experience</dt><dd><c:out value="${profile.yearsExperience}"/> years</dd>
                    <dt>Qualification</dt><dd><c:out value="${empty profile.qualification ? '-' : profile.qualification}"/></dd>
                    <dt>Department</dt><dd><c:out value="${empty profile.departmentName ? '-' : profile.departmentName}"/></dd>
                    <dt>Preferred mode</dt><dd><c:out value="${profile.preferredCommunication}"/></dd>
                    <dt>Profile completeness</dt>
                    <dd><div class="progress"><div class="progress-bar" role="progressbar" style="width: ${profile.completeness}%"><c:out value="${profile.completeness}"/>%</div></div></dd>
                </dl>
            </div></div>
        </div>
    </div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
