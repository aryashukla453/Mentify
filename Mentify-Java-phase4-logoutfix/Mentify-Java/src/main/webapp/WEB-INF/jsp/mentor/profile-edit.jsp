<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Edit Mentor Profile"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <div class="row justify-content-center"><div class="col-lg-9">
    <div class="card mentify-card"><div class="card-body p-4">
        <h1 class="h4 text-mentify mb-3"><c:out value="${isNew ? 'Create your mentor profile' : 'Edit your mentor profile'}"/></h1>
        <c:if test="${not empty errors['form']}"><div class="alert alert-danger"><c:out value="${errors['form']}"/></div></c:if>
        <form action="<c:url value='/mentor/profile/edit'/>" method="post" novalidate>
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <div class="row g-3">
                <div class="col-md-6">
                    <label for="jobTitle" class="form-label">Job title *</label>
                    <input type="text" class="form-control ${not empty errors['jobTitle'] ? 'is-invalid' : ''}" id="jobTitle" name="jobTitle" maxlength="100" value="<c:out value='${form.jobTitle}'/>">
                    <div class="invalid-feedback"><c:out value="${errors['jobTitle']}"/></div>
                </div>
                <div class="col-md-6">
                    <label for="company" class="form-label">Company / organisation *</label>
                    <input type="text" class="form-control ${not empty errors['company'] ? 'is-invalid' : ''}" id="company" name="company" maxlength="100" value="<c:out value='${form.company}'/>">
                    <div class="invalid-feedback"><c:out value="${errors['company']}"/></div>
                </div>
                <div class="col-12">
                    <label for="bio" class="form-label">Professional biography</label>
                    <textarea class="form-control ${not empty errors['bio'] ? 'is-invalid' : ''}" id="bio" name="bio" rows="5" maxlength="2000"><c:out value="${form.bio}"/></textarea>
                    <div class="invalid-feedback"><c:out value="${errors['bio']}"/></div>
                </div>
                <div class="col-md-6">
                    <label for="qualification" class="form-label">Educational qualifications</label>
                    <input type="text" class="form-control ${not empty errors['qualification'] ? 'is-invalid' : ''}" id="qualification" name="qualification" maxlength="150" placeholder="e.g. B.Tech CSE, M.Tech" value="<c:out value='${form.qualification}'/>">
                    <div class="invalid-feedback"><c:out value="${errors['qualification']}"/></div>
                </div>
                <div class="col-md-6">
                    <label for="yearsExperience" class="form-label">Years of experience *</label>
                    <input type="number" min="0" max="60" class="form-control ${not empty errors['yearsExperience'] ? 'is-invalid' : ''}" id="yearsExperience" name="yearsExperience" value="<c:out value='${form.yearsExperience}'/>">
                    <div class="invalid-feedback"><c:out value="${errors['yearsExperience']}"/></div>
                </div>
                <div class="col-md-6">
                    <label for="categoryId" class="form-label">Area of expertise *</label>
                    <select class="form-select ${not empty errors['categoryId'] ? 'is-invalid' : ''}" id="categoryId" name="categoryId">
                        <option value="">Choose...</option>
                        <c:forEach var="c" items="${categories}"><option value="${c.id}" ${form.categoryId == c.id ? 'selected' : ''}><c:out value="${c.name}"/></option></c:forEach>
                    </select>
                    <div class="invalid-feedback"><c:out value="${errors['categoryId']}"/></div>
                </div>
                <div class="col-md-6">
                    <label for="departmentId" class="form-label">Department</label>
                    <select class="form-select" id="departmentId" name="departmentId">
                        <option value="">Not specified</option>
                        <c:forEach var="d" items="${departments}"><option value="${d.id}" ${form.departmentId == d.id ? 'selected' : ''}><c:out value="${d.name}"/></option></c:forEach>
                    </select>
                </div>
                <div class="col-12">
                    <span class="form-label d-block">Skills you can mentor in * (max 15)</span>
                    <div class="skill-checklist ${not empty errors['skillIds'] ? 'border-danger' : ''}">
                        <div class="row">
                        <c:forEach var="s" items="${allSkills}">
                            <div class="col-sm-6 col-lg-4"><div class="form-check">
                                <input class="form-check-input" type="checkbox" name="skillIds" id="skill${s.id}" value="${s.id}" ${form.skillIds.contains(s.id) ? 'checked' : ''}>
                                <label class="form-check-label" for="skill${s.id}"><c:out value="${s.name}"/></label>
                            </div></div>
                        </c:forEach>
                        </div>
                    </div>
                    <c:if test="${not empty errors['skillIds']}"><div class="text-danger small"><c:out value="${errors['skillIds']}"/></div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="preferredCommunication" class="form-label">Preferred way of mentoring</label>
                    <select class="form-select" id="preferredCommunication" name="preferredCommunication">
                        <option value="ANY" ${form.preferredCommunication == 'ANY' ? 'selected' : ''}>Any (video or chat)</option>
                        <option value="VIDEO" ${form.preferredCommunication == 'VIDEO' ? 'selected' : ''}>Video</option>
                        <option value="CHAT" ${form.preferredCommunication == 'CHAT' ? 'selected' : ''}>Chat</option>
                    </select>
                </div>
                <div class="col-md-6 d-flex align-items-end">
                    <div class="form-check form-switch">
                        <input type="hidden" name="_acceptingRequests" value="on"/>
                        <input class="form-check-input" type="checkbox" role="switch" id="acceptingRequests" name="acceptingRequests" value="true" ${form.acceptingRequests ? 'checked' : ''}>
                        <label class="form-check-label" for="acceptingRequests">I am available for new mentees</label>
                    </div>
                </div>
            </div>
            <div class="mt-4">
                <button type="submit" class="btn btn-mentify">Save profile</button>
                <a class="btn btn-outline-secondary ms-2" href="<c:url value='/mentor/dashboard'/>">Cancel</a>
            </div>
        </form>
    </div></div>
    </div></div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
