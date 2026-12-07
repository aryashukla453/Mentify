<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Book a Session"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <a class="small" href="<c:url value='/mentee/mentors/${mentor.id}'/>">&larr; Back to <c:out value="${mentor.fullName}"/></a>
    <h1 class="h3 text-mentify mt-3">Book a session with <c:out value="${mentor.fullName}"/></h1>
    <c:if test="${not empty errors['form']}"><div class="alert alert-danger"><c:out value="${errors['form']}"/></div></c:if>
    <c:if test="${empty days}">
        <div class="alert alert-info">This mentor has no free slots in the next two weeks. Please check again later.</div>
    </c:if>
    <c:if test="${not empty days}">
    <form method="post" action="<c:url value='/mentee/mentors/${mentor.id}/book'/>" novalidate>
        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
        <c:if test="${not empty errors['startAt']}"><div class="text-danger mb-2"><c:out value="${errors['startAt']}"/></div></c:if>
        <div class="row g-3 mb-4">
            <c:forEach var="day" items="${days}">
                <div class="col-md-6 col-lg-4"><div class="card mentify-card h-100"><div class="card-body">
                    <h2 class="h6"><c:out value="${day.dateLabel}"/></h2>
                    <c:forEach var="slot" items="${day.slots}">
                        <div class="form-check">
                            <input class="form-check-input" type="radio" name="startAt" id="slot-${slot.value}" value="${slot.value}" ${param.startAt == slot.value ? 'checked' : ''}>
                            <label class="form-check-label" for="slot-${slot.value}"><c:out value="${slot.startTime}"/> - <c:out value="${slot.endTime}"/></label>
                        </div>
                    </c:forEach>
                </div></div></div>
            </c:forEach>
        </div>
        <div class="row g-3">
            <div class="col-md-3">
                <label for="durationMinutes" class="form-label">Duration</label>
                <select class="form-select ${not empty errors['durationMinutes'] ? 'is-invalid' : ''}" id="durationMinutes" name="durationMinutes">
                    <c:forEach var="m" items="${durations}"><option value="${m}" ${form.durationMinutes == m ? 'selected' : ''}>${m} minutes</option></c:forEach>
                </select>
                <div class="invalid-feedback"><c:out value="${errors['durationMinutes']}"/></div>
            </div>
            <div class="col-md-9">
                <label for="topic" class="form-label">What would you like to discuss? (optional)</label>
                <input type="text" class="form-control ${not empty errors['topic'] ? 'is-invalid' : ''}" id="topic" name="topic" maxlength="200" value="<c:out value='${form.topic}'/>">
                <div class="invalid-feedback"><c:out value="${errors['topic']}"/></div>
            </div>
        </div>
        <p class="small text-muted mt-3">Slots are shown in 1-slot lengths of the mentor's windows; a longer duration must still fit inside the mentor's window and must not overlap another session.</p>
        <button type="submit" class="btn btn-mentify">Request session</button>
    </form>
    </c:if>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
