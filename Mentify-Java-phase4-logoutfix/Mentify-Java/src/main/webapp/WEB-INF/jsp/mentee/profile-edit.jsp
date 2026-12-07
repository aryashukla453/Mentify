<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Edit Profile"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <div class="row justify-content-center"><div class="col-lg-9">
    <div class="card mentify-card"><div class="card-body p-4">
        <h1 class="h4 text-mentify mb-3"><c:out value="${isNew ? 'Create your profile' : 'Edit your profile'}"/></h1>
        <p class="text-muted">The more you tell us, the better your mentor recommendations. Skills and interests are compared with mentor skills.</p>
        <c:if test="${not empty errors['form']}"><div class="alert alert-danger"><c:out value="${errors['form']}"/></div></c:if>
        <form action="<c:url value='/mentee/profile/edit'/>" method="post" novalidate>
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <div class="row g-3">
                <div class="col-md-4">
                    <label for="educationLevel" class="form-label">Education level *</label>
                    <select class="form-select ${not empty errors['educationLevel'] ? 'is-invalid' : ''}" id="educationLevel" name="educationLevel">
                        <c:forEach var="lvl" items="${educationLevels}"><option value="${lvl}" ${form.educationLevel == lvl ? 'selected' : ''}><c:out value="${lvl}"/></option></c:forEach>
                    </select>
                    <div class="invalid-feedback"><c:out value="${errors['educationLevel']}"/></div>
                </div>
                <div class="col-md-5">
                    <label for="institution" class="form-label">Institution</label>
                    <input type="text" class="form-control ${not empty errors['institution'] ? 'is-invalid' : ''}" id="institution" name="institution" maxlength="150" value="<c:out value='${form.institution}'/>">
                    <div class="invalid-feedback"><c:out value="${errors['institution']}"/></div>
                </div>
                <div class="col-md-3">
                    <label for="yearOfStudy" class="form-label">Year of study</label>
                    <input type="number" min="1" max="8" class="form-control ${not empty errors['yearOfStudy'] ? 'is-invalid' : ''}" id="yearOfStudy" name="yearOfStudy" value="<c:out value='${form.yearOfStudy}'/>">
                    <div class="invalid-feedback"><c:out value="${errors['yearOfStudy']}"/></div>
                </div>
                <div class="col-md-6">
                    <label for="departmentId" class="form-label">Department / branch</label>
                    <select class="form-select" id="departmentId" name="departmentId">
                        <option value="">Not specified</option>
                        <c:forEach var="d" items="${departments}"><option value="${d.id}" ${form.departmentId == d.id ? 'selected' : ''}><c:out value="${d.name}"/></option></c:forEach>
                    </select>
                </div>
                <div class="col-md-6">
                    <label for="targetCategoryId" class="form-label">Field where I need mentorship</label>
                    <select class="form-select" id="targetCategoryId" name="targetCategoryId">
                        <option value="">Not specified</option>
                        <c:forEach var="c" items="${categories}"><option value="${c.id}" ${form.targetCategoryId == c.id ? 'selected' : ''}><c:out value="${c.name}"/></option></c:forEach>
                    </select>
                </div>
                <div class="col-12">
                    <label for="careerGoals" class="form-label">Career goals</label>
                    <textarea class="form-control ${not empty errors['careerGoals'] ? 'is-invalid' : ''}" id="careerGoals" name="careerGoals" rows="3" maxlength="1000"><c:out value="${form.careerGoals}"/></textarea>
                    <div class="invalid-feedback"><c:out value="${errors['careerGoals']}"/></div>
                </div>
                <div class="col-12">
                    <label for="mentorshipNeeds" class="form-label">Where do you need mentorship?</label>
                    <textarea class="form-control ${not empty errors['mentorshipNeeds'] ? 'is-invalid' : ''}" id="mentorshipNeeds" name="mentorshipNeeds" rows="3" maxlength="1000"><c:out value="${form.mentorshipNeeds}"/></textarea>
                    <div class="invalid-feedback"><c:out value="${errors['mentorshipNeeds']}"/></div>
                </div>
                <div class="col-md-6">
                    <span class="form-label d-block">Skills I already have (max 15)</span>
                    <div class="skill-checklist"><c:forEach var="s" items="${allSkills}">
                        <div class="form-check">
                            <input class="form-check-input" type="checkbox" name="skillIds" id="skill${s.id}" value="${s.id}" ${form.skillIds.contains(s.id) ? 'checked' : ''}>
                            <label class="form-check-label" for="skill${s.id}"><c:out value="${s.name}"/></label>
                        </div></c:forEach>
                    </div>
                    <c:if test="${not empty errors['skillIds']}"><div class="text-danger small"><c:out value="${errors['skillIds']}"/></div></c:if>
                </div>
                <div class="col-md-6">
                    <span class="form-label d-block">Interests: topics I want to learn (max 15)</span>
                    <div class="skill-checklist"><c:forEach var="s" items="${allSkills}">
                        <div class="form-check">
                            <input class="form-check-input" type="checkbox" name="interestIds" id="interest${s.id}" value="${s.id}" ${form.interestIds.contains(s.id) ? 'checked' : ''}>
                            <label class="form-check-label" for="interest${s.id}"><c:out value="${s.name}"/></label>
                        </div></c:forEach>
                    </div>
                    <c:if test="${not empty errors['interestIds']}"><div class="text-danger small"><c:out value="${errors['interestIds']}"/></div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="preferredCommunication" class="form-label">Preferred way of mentoring</label>
                    <select class="form-select" id="preferredCommunication" name="preferredCommunication">
                        <option value="ANY" ${form.preferredCommunication == 'ANY' ? 'selected' : ''}>Any (video or chat)</option>
                        <option value="VIDEO" ${form.preferredCommunication == 'VIDEO' ? 'selected' : ''}>Video</option>
                        <option value="CHAT" ${form.preferredCommunication == 'CHAT' ? 'selected' : ''}>Chat</option>
                    </select>
                </div>
            </div>
            <div class="mt-4">
                <button type="submit" class="btn btn-mentify">Save profile</button>
                <a class="btn btn-outline-secondary ms-2" href="<c:url value='/mentee/dashboard'/>">Cancel</a>
            </div>
        </form>
    </div></div>
    </div></div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
