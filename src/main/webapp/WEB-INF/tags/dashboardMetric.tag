<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="value" required="true" type="java.lang.Long" %>
<%@ attribute name="description" required="true" %>
<%@ attribute name="icon" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:url var="iconUrl" value="/assets/img/icons.svg#${icon}"/>
<article class="surface overview-metric" data-metric="<c:out value='${icon}'/>">
    <div class="overview-metric-heading">
        <h2><c:out value='${label}'/></h2>
        <span class="overview-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:out value='${iconUrl}'/>"/></svg></span>
    </div>
    <p class="overview-number"><c:out value='${value}'/></p>
    <p class="muted small mb-0"><c:out value='${description}'/></p>
</article>
