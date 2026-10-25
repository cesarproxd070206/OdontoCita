<c:set var="titulo" value="Página no encontrada"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>

<div class="text-center py-5">
    <i class="bi bi-signpost-split display-3 text-secondary"></i>
    <h1 class="h3 mt-3">Página no encontrada</h1>
    <p class="text-secondary">La dirección que abriste no existe.</p>
    <a class="btn btn-odonto" href="${pageContext.request.contextPath}/inicio">Volver al inicio</a>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
