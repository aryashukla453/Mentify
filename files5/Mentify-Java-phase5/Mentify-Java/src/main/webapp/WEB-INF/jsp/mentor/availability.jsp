<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="My Availability"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">My availability</h1>
    <p class="text-muted">Add the weekly time windows in which you accept sessions. Mentees see the free slots of these windows for the next two weeks.</p>
    <div class="row g-4">
        <div class="col-lg-7">
            <c:if test="${empty windows}"><div class="alert alert-info">No availability yet. Add your first window.</div></c:if>
            <c:if test="${not empty windows}">
            <div class="table-responsive"><table class="table align-middle bg-white">
                <thead><tr><th>Day</th><th>Time</th><th>Slot</th><th>Status</th><th></th></tr></thead>
                <tbody>
                <c:forEach var="w" items="${windows}">
                    <tr>
                        <td><c:out value="${w.dayLabel}"/></td>
                        <td><c:out value="${w.startTime}"/> - <c:out value="${w.endTime}"/></td>
                        <td><c:out value="${w.slotMinutes}"/> min</td>
                        <td><span class="badge text-bg-${w.active ? 'success' : 'secondary'}">${w.active ? 'ON' : 'OFF'}</span></td>
                        <td class="text-end">
                            <form class="d-inline" method="post" action="<c:url value='/mentor/availability/${w.id}/${w.active ? "disable" : "enable"}'/>">
                                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                <button class="btn btn-sm btn-outline-secondary" type="submit">${w.active ? 'Switch off' : 'Switch on'}</button></form>
                            <form class="d-inline" method="post" action="<c:url value='/mentor/availability/${w.id}/delete'/>">
                                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                <button class="btn btn-sm btn-outline-danger" type="submit">Delete</button></form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table></div>
            </c:if>
        </div>
        <div class="col-lg-5">
            <div class="card mentify-card"><div class="card-body">
                <h2 class="h5">Add a window</h2>
                <c:if test="${not empty errors['form']}"><div class="alert alert-danger"><c:out value="${errors['form']}"/></div></c:if>
                <form method="post" action="<c:url value='/mentor/availability'/>" novalidate>
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                    <div class="mb-3">
                        <label for="dayOfWeek" class="form-label">Day</label>
                        <select class="form-select ${not empty errors['dayOfWeek'] ? 'is-invalid' : ''}" id="dayOfWeek" name="dayOfWeek">
                            <option value="">Choose...</option>
                            <c:forEach var="d" items="${days}"><option value="${d}" ${form.dayOfWeek == d ? 'selected' : ''}><c:out value="${d}"/></option></c:forEach>
                        </select>
                        <div class="invalid-feedback"><c:out value="${errors['dayOfWeek']}"/></div>
                    </div>
                    <div class="row g-3 mb-3">
                        <div class="col-6">
                            <label for="startTime" class="form-label">From</label>
                            <input type="time" class="form-control ${not empty errors['startTime'] ? 'is-invalid' : ''}" id="startTime" name="startTime" value="<c:out value='${param.startTime}'/>">
                            <div class="invalid-feedback"><c:out value="${errors['startTime']}"/></div>
                        </div>
                        <div class="col-6">
                            <label for="endTime" class="form-label">To</label>
                            <input type="time" class="form-control ${not empty errors['endTime'] ? 'is-invalid' : ''}" id="endTime" name="endTime" value="<c:out value='${param.endTime}'/>">
                            <div class="invalid-feedback"><c:out value="${errors['endTime']}"/></div>
                        </div>
                    </div>
                    <div class="mb-3">
                        <label for="slotMinutes" class="form-label">Slot length</label>
                        <select class="form-select" id="slotMinutes" name="slotMinutes">
                            <c:forEach var="m" items="${slotOptions}"><option value="${m}" ${form.slotMinutes == m ? 'selected' : ''}>${m} minutes</option></c:forEach>
                        </select>
                    </div>
                    <button type="submit" class="btn btn-mentify">Add window</button>
                </form>
            </div></div>
        </div>
    </div>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
