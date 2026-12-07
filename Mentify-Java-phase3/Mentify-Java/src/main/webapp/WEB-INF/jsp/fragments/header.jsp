<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  Shared page header. Usage:
  <jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Page title"/></jsp:include>
  Closes with fragments/footer.jsp.
--%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${param.title}" default="Mentify"/> | Mentify</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="<c:url value='/css/mentify.css'/>" rel="stylesheet">
</head>
<body class="d-flex flex-column min-vh-100">
