<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="My Profile"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <div class="d-flex justify-content-between align-items-start flex-wrap mb-3">
        <div>
            <h1 class="h3 text-mentify mb-1"><c:out value="${profile.fullName}"/></h1>
            <p class="text-muted mb-0"><c:out value="${profile.educationLevel}"/><c:if test="${not empty profile.institution}"> &middot; <c:out value="${profile.institution}"/></c:if></p>
        </div>
        <div>
            <a class="btn btn-outline-secondary me-2" href="<c:url value='/mentee/recommendations'/>">See recommended mentors</a>
            <a class="btn btn-mentify" href="<c:url value='/mentee/profile/edit'/>">Edit profile</a>
        </div>
    </div>
    <div class="row g-4">
        <div class="col-lg-8">
            <div class="card mentify-card mb-4"><div class="card-body">
                <h2 class="h5">Career goals</h2>
                <p class="pre-line"><c:out value="${empty profile.careerGoals ? 'Not added yet.' : profile.careerGoals}"/></p>
                <h2 class="h5">Where I need mentorship</h2>
                <p class="pre-line mb-0"><c:out value="${empty profile.mentorshipNeeds ? 'Not added yet.' : profile.mentorshipNeeds}"/></p>
            </div></div>
            <div class="card mentify-card"><div class="card-body">
                <h2 class="h5">My skills</h2>
                <p><c:forEach var="sk" items="${profile.skills}"><span class="badge skill-badge me-1 mb-1"><c:out value="${sk}"/></span></c:forEach>
                   <c:if test="${empty profile.skills}"><span class="text-muted">None selected</span></c:if></p>
                <h2 class="h5">Academic interests / topics I want to learn</h2>
                <p class="mb-0"><c:forEach var="sk" items="${profile.interests}"><span class="badge skill-badge me-1 mb-1"><c:out value="${sk}"/></span></c:forEach>
                   <c:if test="${empty profile.interests}"><span class="text-muted">None selected</span></c:if></p>
            </div></div>
        </div>
        <div class="col-lg-4">
            <div class="card mentify-card"><div class="card-body">
                <h2 class="h5">Details</h2>
                <dl class="mb-0">
                    <dt>Field where mentorship is needed</dt><dd><c:out value="${empty profile.targetCategoryName ? '-' : profile.targetCategoryName}"/></dd>
                    <dt>Department</dt><dd><c:out value="${empty profile.departmentName ? '-' : profile.departmentName}"/></dd>
                    <dt>Year of study</dt><dd><c:out value="${empty profile.yearOfStudy ? '-' : profile.yearOfStudy}"/></dd>
                    <dt>Preferred mode</dt><dd><c:out value="${profile.preferredCommunication}"/></dd>
                    <dt>Profile completeness</dt>
                    <dd><div class="progress"><div class="progress-bar" role="progressbar" style="width: ${profile.completeness}%"><c:out value="${profile.completeness}"/>%</div></div></dd>
                </dl>
            </div></div>
        </div>
    </div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
