<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="firstName" required="true" %>
<%@ attribute name="lastName" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<span class="oc-avatar patient-avatar" aria-hidden="true"><c:out value="${fn:substring(fn:trim(firstName), 0, 1)}"/><c:out value="${fn:substring(fn:trim(lastName), 0, 1)}"/></span>
