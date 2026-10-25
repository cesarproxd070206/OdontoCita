<c:set var="titulo" value="${f.nuevo ? 'Nueva especialidad' : 'Editar especialidad'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="especialidades"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<h2 class="h5 mb-3">${titulo}</h2>
<div class="card border-0 shadow-sm form-angosto">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/especialidades">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="guardar">
            <input type="hidden" name="id" value="<c:out value='${f.v.id}'/>">
            <label for="nombre" class="form-label">Nombre <span class="text-danger" aria-hidden="true">*</span></label>
            <input type="text" class="form-control ${not empty errores.nombre ? 'is-invalid' : ''}" id="nombre" name="nombre"
                   value="<c:out value='${f.v.nombre}'/>" maxlength="100" required
                   ${not empty errores.nombre ? 'aria-describedby="nombre-error"' : ''}>
            <c:if test="${not empty errores.nombre}"><div id="nombre-error" class="invalid-feedback">${errores.nombre}</div></c:if>
            <div class="d-flex gap-2 mt-4">
                <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i> Guardar</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/especialidades">Cancelar</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
