<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Expects ${bookings} (List of BookingView) and <jsp:param name="role" value="mentor|mentee"/>. Buttons follow the can* flags. --%>
<c:set var="role" value="${param.role}"/>
<c:if test="${empty bookings}"><div class="alert alert-info">No sessions yet.</div></c:if>
<c:if test="${not empty bookings}">
<div class="table-responsive"><table class="table align-middle bg-white">
    <thead><tr><th>With</th><th>Date</th><th>Time</th><th>Topic</th><th>Status</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="b" items="${bookings}">
        <tr>
            <td><c:out value="${b.counterpartName}"/></td>
            <td><c:out value="${b.dateLabel}"/></td>
            <td><c:out value="${b.startTime}"/> - <c:out value="${b.endTime}"/> <small class="text-muted">(<c:out value="${b.durationMinutes}"/> min)</small></td>
            <td><c:out value="${empty b.topic ? '-' : b.topic}"/></td>
            <td><span class="badge text-bg-${b.status == 'CONFIRMED' || b.status == 'COMPLETED' ? 'success' : (b.status == 'REQUESTED' ? 'warning' : 'secondary')}"><c:out value="${b.status}"/></span></td>
            <td class="text-end">
                <c:if test="${b.canConfirm}">
                    <form class="d-inline" method="post" action="<c:url value='/${role}/bookings/${b.id}/confirm'/>">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                        <button class="btn btn-sm btn-mentify" type="submit">Confirm</button></form>
                </c:if>
                <c:if test="${b.canReject}">
                    <form class="d-inline" method="post" action="<c:url value='/${role}/bookings/${b.id}/reject'/>">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                        <button class="btn btn-sm btn-outline-secondary" type="submit">Reject</button></form>
                </c:if>
                <c:if test="${b.canComplete}">
                    <form class="d-inline" method="post" action="<c:url value='/${role}/bookings/${b.id}/complete'/>">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                        <button class="btn btn-sm btn-outline-success" type="submit">Mark completed</button></form>
                </c:if>
                <c:if test="${b.canCancel}">
                    <form class="d-inline" method="post" action="<c:url value='/${role}/bookings/${b.id}/cancel'/>">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                        <button class="btn btn-sm btn-outline-danger" type="submit">Cancel</button></form>
                </c:if>
            </td>
        </tr>
    </c:forEach>
    </tbody>
</table></div>
</c:if>
