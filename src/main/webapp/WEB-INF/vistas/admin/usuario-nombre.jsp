<c:set var="titulo" value="Cambiar nombre"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="usuarios"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<h2 class="h5 mb-1">Cambiar nombre</h2>
<p class="text-secondary mb-3">Cuenta <span class="font-monospace"><c:out value="${cuenta.username}"/></span> · <c:out value="${cuenta.rol.descripcion}"/></p>
<div class="card border-0 shadow-sm form-angosto">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/usuarios">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="nombre">
            <input type="hidden" name="id" value="${cuenta.id}">
            <label for="nombreCompleto" class="form-label">Nombre y apellidos</label>
            <input type="text" class="form-control ${not empty errores.nombreCompleto ? 'is-invalid' : ''}" id="nombreCompleto" name="nombreCompleto"
                   value="<c:out value='${f.v.nombreCompleto}'/>" maxlength="120" required autocomplete="off"
                   aria-describedby="nombreCompleto-ayuda${not empty errores.nombreCompleto ? ' nombreCompleto-error' : ''}">
            <div id="nombreCompleto-ayuda" class="form-text">De la persona que usa la cuenta. Sale en las constancias de cobro.</div>
            <c:if test="${not empty errores.nombreCompleto}"><div id="nombreCompleto-error" class="invalid-feedback">${errores.nombreCompleto}</div></c:if>
            <div class="d-flex gap-2 mt-4">
                <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i> Guardar nombre</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/usuarios">Cancelar</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
