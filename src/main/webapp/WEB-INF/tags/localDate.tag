<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="value" required="true" type="java.lang.Object" %>
<%@ attribute name="fallback" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:choose>
    <c:when test="${not empty value}">
        <fmt:setLocale value="es_PE"/>
        <fmt:parseDate value="${value.toString()}" pattern="yyyy-MM-dd" timeZone="America/Lima" var="parsed"/>
        <time datetime="<c:out value='${value}'/>"><fmt:formatDate value="${parsed}" pattern="dd MMM yyyy" timeZone="America/Lima"/></time>
    </c:when>
    <c:otherwise><c:out value="${fallback}"/></c:otherwise>
</c:choose>
