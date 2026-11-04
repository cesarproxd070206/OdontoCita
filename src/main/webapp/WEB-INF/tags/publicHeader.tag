<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="showLogin" required="true" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<a class="visually-hidden-focusable oc-skip-link" href="#contenido-principal">Ir al contenido principal</a>
<header class="public-header">
    <div class="public-shell public-header-inner">
        <a class="public-brand" href="<c:url value='/'/>">
            <img src="<c:url value='/assets/img/favicon.svg'/>" width="42" height="42" alt="">
            <span>OdontoCita</span>
        </a>
        <c:if test="${showLogin}">
            <a class="btn btn-outline-secondary public-action" href="<c:url value='/login'/>">Iniciar sesión <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
        </c:if>
    </div>
</header>
