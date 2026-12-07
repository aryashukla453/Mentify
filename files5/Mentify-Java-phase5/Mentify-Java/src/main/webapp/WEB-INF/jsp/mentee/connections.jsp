<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="My Requests"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h1 class="h3 text-mentify">My mentorship requests</h1>
    <c:if test="${empty connections}">
        <div class="alert alert-info">You have not contacted any mentor yet. <a href="<c:url value='/mentee/mentors'/>">Find a mentor</a>.</div>
    </c:if>
    <c:if test="${not empty connections}">
    <div class="table-responsive"><table class="table align-middle bg-white">
        <thead><tr><th>Mentor</th><th>Sent</th><th>Status</th><th>Your message</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="cn" items="${connections}">
            <tr>
                <td><c:out value="${cn.counterpartName}"/></td>
                <td><c:out value="${cn.requestedAt}"/></td>
                <td><span class="badge text-bg-${cn.status == 'ACCEPTED' ? 'success' : (cn.status == 'PENDING' ? 'warning' : 'secondary')}"><c:out value="${cn.status}"/></span></td>
                <td><c:out value="${empty cn.introMessage ? '-' : cn.introMessage}"/></td>
                <td class="text-end">
                    <c:if test="${cn.canWithdraw}">
                        <form class="d-inline" method="post" action="<c:url value='/mentee/connections/${cn.id}/withdraw'/>">
                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                            <button class="btn btn-sm btn-outline-danger" type="submit">Withdraw</button></form>
                    </c:if>
                    <c:if test="${cn.canBook}">
                        <a class="btn btn-sm btn-mentify" href="<c:url value='/mentee/mentors/${cn.mentorProfileId}/book'/>">Book a session</a>
                    </c:if>
                    <c:if test="${not empty cn.mentorProfileId}">
                        <a class="btn btn-sm btn-outline-secondary" href="<c:url value='/mentee/mentors/${cn.mentorProfileId}'/>">Profile</a>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        </tbody>
    </table></div>
    </c:if>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
