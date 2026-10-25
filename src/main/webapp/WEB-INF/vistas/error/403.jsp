<c:set var="titulo" value="Acceso denegado"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>

<div class="text-center py-5">
    <i class="bi bi-shield-lock display-3 text-warning"></i>
    <h1 class="h3 mt-3">Acceso denegado</h1>
    <p class="text-secondary">Tu usuario no tiene permiso para esta opción, o el formulario venció. Si recargaste
        una página antigua, vuelve a abrirla desde el menú.</p>
    <a class="btn btn-odonto" href="${pageContext.request.contextPath}/inicio">Volver al inicio</a>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
