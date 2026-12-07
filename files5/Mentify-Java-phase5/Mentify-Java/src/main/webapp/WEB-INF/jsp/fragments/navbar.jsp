<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- ${currentUser} is supplied to every page by CurrentUserAdvice (null when logged out). --%>
<nav class="navbar navbar-expand-lg navbar-dark mentify-navbar">
    <div class="container">
        <a class="navbar-brand fw-bold" href="<c:url value='/'/>">Mentify</a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse"
                data-bs-target="#mainNav" aria-controls="mainNav" aria-expanded="false" aria-label="Toggle navigation">
            <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="mainNav">
            <ul class="navbar-nav ms-auto align-items-lg-center">
                <li class="nav-item"><a class="nav-link" href="<c:url value='/'/>">Home</a></li>
                <li class="nav-item"><a class="nav-link" href="<c:url value='/swagger-ui.html'/>">API Docs</a></li>
                <c:choose>
                    <c:when test="${not empty currentUser}">
                        <li class="nav-item"><a class="nav-link" href="<c:url value='${currentUser.dashboardPath}'/>">Dashboard</a></li>
                        <c:if test="${currentUser.mentee}">
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentee/mentors'/>">Find Mentors</a></li>
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentee/recommendations'/>">Recommended</a></li>
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentee/connections'/>">Requests</a></li>
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentee/bookings'/>">Sessions</a></li>
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentee/profile'/>">My Profile</a></li>
                        </c:if>
                        <c:if test="${currentUser.mentor}">
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentor/requests'/>">Requests</a></li>
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentor/availability'/>">Availability</a></li>
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentor/bookings'/>">Sessions</a></li>
                            <li class="nav-item"><a class="nav-link" href="<c:url value='/mentor/profile'/>">My Profile</a></li>
                        </c:if>
                        <li class="nav-item"><span class="navbar-text px-lg-2"><c:out value="${currentUser.fullName}"/></span></li>
                        <li class="nav-item">
                            <form action="<c:url value='/logout'/>" method="post" class="d-inline">
                                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                <button type="submit" class="btn btn-outline-light btn-sm ms-lg-2">Log out</button>
                            </form>
                        </li>
                    </c:when>
                    <c:otherwise>
                        <li class="nav-item"><a class="nav-link" href="<c:url value='/login'/>">Login</a></li>
                        <li class="nav-item"><a class="btn btn-light btn-sm ms-lg-2" href="<c:url value='/register'/>">Register</a></li>
                    </c:otherwise>
                </c:choose>
            </ul>
        </div>
    </div>
</nav>
