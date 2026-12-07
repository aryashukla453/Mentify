<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<nav class="navbar navbar-expand-lg navbar-dark mentify-navbar">
    <div class="container">
        <a class="navbar-brand fw-bold" href="<c:url value='/'/>">Mentify</a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse"
                data-bs-target="#mainNav" aria-controls="mainNav" aria-expanded="false" aria-label="Toggle navigation">
            <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="mainNav">
            <ul class="navbar-nav ms-auto">
                <li class="nav-item"><a class="nav-link" href="<c:url value='/'/>">Home</a></li>
                <li class="nav-item"><a class="nav-link" href="<c:url value='/swagger-ui.html'/>">API Docs</a></li>
            </ul>
        </div>
    </div>
</nav>
