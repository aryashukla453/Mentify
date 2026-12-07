<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Rendered for business exceptions (WebExceptionHandler) and for Spring Boot's /error mapping. --%>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Something went wrong"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5 text-center">
    <p class="display-3 fw-bold text-mentify"><c:out value="${empty status ? 'Error' : status}"/></p>
    <h1 class="h4"><c:out value="${empty error ? 'Something went wrong' : error}"/></h1>
    <c:if test="${not empty message}">
        <p class="text-muted"><c:out value="${message}"/></p>
    </c:if>
    <a class="btn btn-mentify mt-3" href="<c:url value='/'/>">Back to home</a>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
