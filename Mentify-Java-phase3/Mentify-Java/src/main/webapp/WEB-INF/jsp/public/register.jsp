<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Register"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<%-- On a failed submit the form is refilled from ${param.*}; field messages come from ${errors}. --%>
<main class="container py-5">
    <div class="row justify-content-center">
        <div class="col-md-8 col-lg-6">
            <div class="card mentify-card"><div class="card-body p-4">
                <h1 class="h4 text-mentify mb-3">Create your Mentify account</h1>
                <c:if test="${not empty errors['form']}">
                    <div class="alert alert-danger"><c:out value="${errors['form']}"/></div>
                </c:if>
                <form action="<c:url value='/register'/>" method="post" novalidate>
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                    <div class="mb-3">
                        <label for="fullName" class="form-label">Full name</label>
                        <input type="text" class="form-control ${not empty errors['fullName'] ? 'is-invalid' : ''}" id="fullName" name="fullName" value="<c:out value='${param.fullName}'/>" required>
                        <div class="invalid-feedback"><c:out value="${errors['fullName']}"/></div>
                    </div>
                    <div class="mb-3">
                        <label for="email" class="form-label">Email</label>
                        <input type="email" class="form-control ${not empty errors['email'] ? 'is-invalid' : ''}" id="email" name="email" value="<c:out value='${param.email}'/>" required>
                        <div class="invalid-feedback"><c:out value="${errors['email']}"/></div>
                    </div>
                    <div class="mb-3">
                        <label for="password" class="form-label">Password</label>
                        <input type="password" class="form-control ${not empty errors['password'] ? 'is-invalid' : ''}" id="password" name="password" required>
                        <div class="form-text">8-72 characters, at least one letter and one digit.</div>
                        <div class="invalid-feedback"><c:out value="${errors['password']}"/></div>
                    </div>
                    <div class="mb-3">
                        <label for="confirmPassword" class="form-label">Confirm password</label>
                        <input type="password" class="form-control ${not empty errors['confirmPassword'] ? 'is-invalid' : ''}" id="confirmPassword" name="confirmPassword" required>
                        <div class="invalid-feedback"><c:out value="${errors['confirmPassword']}"/></div>
                    </div>
                    <div class="mb-3">
                        <span class="form-label d-block">I want to join as</span>
                        <div class="form-check form-check-inline">
                            <input class="form-check-input" type="radio" name="role" id="roleMentee" value="MENTEE" ${param.role == 'MENTOR' ? '' : 'checked'}>
                            <label class="form-check-label" for="roleMentee">Mentee (find a mentor)</label>
                        </div>
                        <div class="form-check form-check-inline">
                            <input class="form-check-input" type="radio" name="role" id="roleMentor" value="MENTOR" ${param.role == 'MENTOR' ? 'checked' : ''}>
                            <label class="form-check-label" for="roleMentor">Mentor (guide others)</label>
                        </div>
                        <c:if test="${not empty errors['role']}"><div class="text-danger small"><c:out value="${errors['role']}"/></div></c:if>
                    </div>
                    <button type="submit" class="btn btn-mentify w-100">Register</button>
                </form>
                <p class="small mt-3 mb-0">Already registered? <a href="<c:url value='/login'/>">Log in</a></p>
            </div></div>
        </div>
    </div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
