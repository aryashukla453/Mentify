<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Mentor Profile"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <a class="small" href="<c:url value='/mentee/mentors'/>">&larr; Back to mentors</a>
    <div class="d-flex align-items-center mt-3 mb-4">
        <span class="avatar-circle me-3"><c:out value="${fn:substring(mentor.fullName, 0, 1)}"/></span>
        <div>
            <h1 class="h3 text-mentify mb-0"><c:out value="${mentor.fullName}"/></h1>
            <span class="text-muted"><c:out value="${mentor.jobTitle}"/> &middot; <c:out value="${mentor.company}"/></span>
        </div>
    </div>
    <div class="row g-4">
        <div class="col-lg-8">
            <div class="card mentify-card mb-4"><div class="card-body">
                <h2 class="h5">About</h2>
                <p class="pre-line mb-0"><c:out value="${empty mentor.bio ? 'This mentor has not added a biography yet.' : mentor.bio}"/></p>
            </div></div>
            <div class="card mentify-card"><div class="card-body">
                <h2 class="h5">Skills</h2>
                <c:forEach var="sk" items="${mentor.skills}"><span class="badge skill-badge me-1 mb-1"><c:out value="${sk}"/></span></c:forEach>
            </div></div>
        </div>
        <div class="col-lg-4">
            <div class="card mentify-card"><div class="card-body">
                <h2 class="h5">At a glance</h2>
                <p><c:choose>
                    <c:when test="${mentor.acceptingRequests}"><span class="badge text-bg-success">Available for mentorship</span></c:when>
                    <c:otherwise><span class="badge text-bg-secondary">Not accepting new mentees</span></c:otherwise>
                </c:choose></p>
                <dl class="mb-0">
                    <dt>Area of expertise</dt><dd><c:out value="${empty mentor.categoryName ? '-' : mentor.categoryName}"/></dd>
                    <dt>Experience</dt><dd><c:out value="${mentor.yearsExperience}"/> years</dd>
                    <dt>Qualification</dt><dd><c:out value="${empty mentor.qualification ? '-' : mentor.qualification}"/></dd>
                    <dt>Department</dt><dd><c:out value="${empty mentor.departmentName ? '-' : mentor.departmentName}"/></dd>
                    <dt>Preferred mode</dt><dd><c:out value="${mentor.preferredCommunication}"/></dd>
                    <dt>Rating</dt>
                    <dd><c:choose>
                        <c:when test="${mentor.reviewCount > 0}"><c:out value="${mentor.avgRating}"/> / 5 (<c:out value="${mentor.reviewCount}"/> reviews)</c:when>
                        <c:otherwise>No reviews yet</c:otherwise>
                    </c:choose></dd>
                </dl>
                <hr>
                <h3 class="h6">Mentorship</h3>
                <c:choose>
                    <c:when test="${not empty connection and connection.status == 'ACCEPTED'}">
                        <p><span class="badge text-bg-success">Connected</span></p>
                        <a class="btn btn-mentify btn-sm" href="<c:url value='/mentee/mentors/${mentor.id}/book'/>">Book a session</a>
                    </c:when>
                    <c:when test="${not empty connection and connection.status == 'PENDING'}">
                        <p><span class="badge text-bg-warning">Request pending</span></p>
                        <form method="post" action="<c:url value='/mentee/connections/${connection.id}/withdraw'/>">
                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                            <button class="btn btn-outline-danger btn-sm" type="submit">Withdraw request</button>
                        </form>
                    </c:when>
                    <c:when test="${not mentor.acceptingRequests}">
                        <p class="small text-muted mb-0">This mentor is not accepting new mentees right now.</p>
                    </c:when>
                    <c:otherwise>
                        <c:if test="${not empty connection}"><p><span class="badge text-bg-secondary"><c:out value="${connection.status}"/></span> You can send a new request.</p></c:if>
                        <form method="post" action="<c:url value='/mentee/mentors/${mentor.id}/request'/>">
                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                            <label for="introMessage" class="form-label small">Introduce yourself (optional)</label>
                            <textarea class="form-control mb-2" id="introMessage" name="introMessage" rows="3" maxlength="500"></textarea>
                            <button class="btn btn-mentify btn-sm" type="submit">Request mentorship</button>
                        </form>
                    </c:otherwise>
                </c:choose>
            </div></div>
        </div>
    </div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
