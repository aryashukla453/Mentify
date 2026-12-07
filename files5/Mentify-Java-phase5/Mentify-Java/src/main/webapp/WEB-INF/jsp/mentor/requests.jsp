<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Mentorship Requests"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">Mentorship requests</h1>
    <p class="text-muted">Mentees can book sessions with you only after you accept their request.</p>
    <c:if test="${empty connections}"><div class="alert alert-info">No requests yet.</div></c:if>
    <c:if test="${not empty connections}">
    <div class="table-responsive"><table class="table align-middle bg-white">
        <thead><tr><th>Mentee</th><th>Sent</th><th>Message</th><th>Status</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="cn" items="${connections}">
            <tr>
                <td><c:out value="${cn.counterpartName}"/></td>
                <td><c:out value="${cn.requestedAt}"/></td>
                <td><c:out value="${empty cn.introMessage ? '-' : cn.introMessage}"/></td>
                <td><span class="badge text-bg-${cn.status == 'ACCEPTED' ? 'success' : (cn.status == 'PENDING' ? 'warning' : 'secondary')}"><c:out value="${cn.status}"/></span></td>
                <td class="text-end">
                    <c:if test="${cn.canAccept}">
                        <form class="d-inline" method="post" action="<c:url value='/mentor/requests/${cn.id}/accept'/>">
                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                            <button class="btn btn-sm btn-mentify" type="submit">Accept</button></form>
                    </c:if>
                    <c:if test="${cn.canReject}">
                        <form class="d-inline" method="post" action="<c:url value='/mentor/requests/${cn.id}/reject'/>">
                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                            <button class="btn btn-sm btn-outline-secondary" type="submit">Reject</button></form>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        </tbody>
    </table></div>
    </c:if>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
