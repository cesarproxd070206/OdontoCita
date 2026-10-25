<%@ page isErrorPage="true" %>
<c:set var="titulo" value="Error"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>

<%-- No se muestra el detalle técnico al usuario; queda en el registro de Tomcat --%>
<div class="text-center py-5">
    <i class="bi bi-exclamation-triangle display-3 text-danger"></i>
    <h1 class="h3 mt-3">Ocurrió un error</h1>
    <p class="text-secondary">No se pudo completar la operación. Inténtalo de nuevo o avisa al administrador.</p>
    <a class="btn btn-odonto" href="${pageContext.request.contextPath}/inicio">Volver al inicio</a>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
