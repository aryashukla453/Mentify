<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Welcome"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>

<header class="mentify-hero text-white">
    <div class="container py-5">
        <div class="row align-items-center py-4">
            <div class="col-lg-8">
                <h1 class="display-5 fw-bold">Mentify</h1>
                <p class="lead mb-0">A bridge that connects ambition with guidance. Find the right mentor, chat in real time,
                    schedule sessions and meet over video &ndash; all in one place.</p>
                <c:choose>
                    <c:when test="${not empty currentUser}">
                        <a class="btn btn-light mt-4" href="<c:url value='${currentUser.dashboardPath}'/>">Go to your dashboard</a>
                    </c:when>
                    <c:otherwise>
                        <a class="btn btn-light mt-4 me-2" href="<c:url value='/register'/>">Get started</a>
                        <a class="btn btn-outline-light mt-4" href="<c:url value='/login'/>">Log in</a>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</header>

<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <h2 class="h3 mb-4 text-mentify">What Mentify offers</h2>
    <div class="row g-4">
        <div class="col-md-6 col-lg-4">
            <div class="card h-100 mentify-card"><div class="card-body">
                <h3 class="h5">Mentor-Mentee Matchmaking</h3>
                <p class="mb-0">Ranked mentor recommendations based on your skills, interests, field, experience and availability.</p>
            </div></div>
        </div>
        <div class="col-md-6 col-lg-4">
            <div class="card h-100 mentify-card"><div class="card-body">
                <h3 class="h5">Real-Time Chat</h3>
                <p class="mb-0">Message your connected mentor or mentee instantly, with the full history saved.</p>
            </div></div>
        </div>
        <div class="col-md-6 col-lg-4">
            <div class="card h-100 mentify-card"><div class="card-body">
                <h3 class="h5">Scheduling &amp; Reminders</h3>
                <p class="mb-0">Book sessions in a mentor's available slots and get automated reminders.</p>
            </div></div>
        </div>
        <div class="col-md-6 col-lg-4">
            <div class="card h-100 mentify-card"><div class="card-body">
                <h3 class="h5">Built-in Video Calling</h3>
                <p class="mb-0">Join your one-on-one session directly from the platform &ndash; only the two participants can enter.</p>
            </div></div>
        </div>
        <div class="col-md-6 col-lg-4">
            <div class="card h-100 mentify-card"><div class="card-body">
                <h3 class="h5">Ratings &amp; Reviews</h3>
                <p class="mb-0">Mentees review completed sessions, keeping mentorship transparent and reliable.</p>
            </div></div>
        </div>
    </div>
</main>

<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
