<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp"><jsp:param name="title" value="Find Mentors"/></jsp:include>
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp"/>
<main class="container py-5">
    <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp"/>
    <div class="d-flex justify-content-between align-items-center flex-wrap mb-3">
        <h1 class="h3 text-mentify mb-0">Find a mentor</h1>
        <a class="btn btn-outline-secondary" href="<c:url value='/mentee/recommendations'/>">Recommended for me</a>
    </div>

    <form method="get" action="<c:url value='/mentee/mentors'/>" class="card mentify-card mb-4"><div class="card-body">
        <div class="row g-3">
            <div class="col-md-4">
                <label for="q" class="form-label">Mentor name</label>
                <input type="text" class="form-control" id="q" name="q" maxlength="100" value="<c:out value='${criteria.q}'/>" placeholder="Search by name">
            </div>
            <div class="col-md-4">
                <label for="categoryId" class="form-label">Expertise</label>
                <select class="form-select" id="categoryId" name="categoryId">
                    <option value="">Any field</option>
                    <c:forEach var="c" items="${categories}"><option value="${c.id}" ${criteria.categoryId == c.id ? 'selected' : ''}><c:out value="${c.name}"/></option></c:forEach>
                </select>
            </div>
            <div class="col-md-2">
                <label for="minYears" class="form-label">Min. years</label>
                <input type="number" min="0" max="60" class="form-control" id="minYears" name="minYears" value="<c:out value='${criteria.minYears}'/>">
            </div>
            <div class="col-md-2">
                <label for="availability" class="form-label">Availability</label>
                <select class="form-select" id="availability" name="availability">
                    <option value="available" ${criteria.availability != 'all' ? 'selected' : ''}>Available now</option>
                    <option value="all" ${criteria.availability == 'all' ? 'selected' : ''}>Everyone</option>
                </select>
            </div>
            <div class="col-12">
                <details ${not empty criteria.skillIds ? 'open' : ''}>
                    <summary class="form-label">Filter by skills (mentors having any selected skill)</summary>
                    <div class="skill-checklist mt-2"><div class="row">
                        <c:forEach var="s" items="${allSkills}">
                            <div class="col-sm-6 col-lg-3"><div class="form-check">
                                <input class="form-check-input" type="checkbox" name="skillIds" id="fs${s.id}" value="${s.id}" ${criteria.skillIds.contains(s.id) ? 'checked' : ''}>
                                <label class="form-check-label" for="fs${s.id}"><c:out value="${s.name}"/></label>
                            </div></div>
                        </c:forEach>
                    </div></div>
                </details>
            </div>
            <div class="col-md-4">
                <label for="sort" class="form-label">Sort by</label>
                <select class="form-select" id="sort" name="sort">
                    <option value="experience" ${criteria.sort == 'experience' ? 'selected' : ''}>Most experienced</option>
                    <option value="rating" ${criteria.sort == 'rating' ? 'selected' : ''}>Highest rated</option>
                    <option value="name" ${criteria.sort == 'name' ? 'selected' : ''}>Name (A-Z)</option>
                </select>
            </div>
            <div class="col-md-8 d-flex align-items-end justify-content-md-end">
                <a class="btn btn-outline-secondary me-2" href="<c:url value='/mentee/mentors'/>">Reset</a>
                <button type="submit" class="btn btn-mentify">Search</button>
            </div>
        </div>
    </div></form>

    <p class="text-muted"><c:out value="${result.totalElements}"/> mentor(s) found</p>
    <c:if test="${empty result.content}">
        <div class="alert alert-info">No mentors match these filters. Try removing a filter or choosing "Everyone".</div>
    </c:if>
    <div class="row g-4">
        <c:forEach var="mentorItem" items="${result.content}">
            <div class="col-md-6 col-lg-4">
                <c:set var="mentorCard" value="${mentorItem}" scope="request"/>
                <jsp:include page="/WEB-INF/jsp/fragments/mentor-card.jsp"/>
            </div>
        </c:forEach>
    </div>

    <c:if test="${result.totalPages > 1}">
        <nav class="mt-4" aria-label="Mentor pages"><ul class="pagination justify-content-center">
            <li class="page-item ${result.hasPrevious ? '' : 'disabled'}">
                <a class="page-link" href="<c:url value='/mentee/mentors'/>?<c:out value='${queryString}'/>&amp;page=${result.page - 1}">Previous</a>
            </li>
            <c:forEach begin="0" end="${result.totalPages - 1}" var="i">
                <li class="page-item ${i == result.page ? 'active' : ''}">
                    <a class="page-link" href="<c:url value='/mentee/mentors'/>?<c:out value='${queryString}'/>&amp;page=${i}"><c:out value="${i + 1}"/></a>
                </li>
            </c:forEach>
            <li class="page-item ${result.hasNext ? '' : 'disabled'}">
                <a class="page-link" href="<c:url value='/mentee/mentors'/>?<c:out value='${queryString}'/>&amp;page=${result.page + 1}">Next</a>
            </li>
        </ul></nav>
    </c:if>
</main>
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp"/>
