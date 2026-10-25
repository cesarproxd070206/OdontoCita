<c:set var="titulo" value="${f.nuevo ? 'Nuevo tratamiento' : 'Editar tratamiento'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="tratamientos"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<h2 class="h5 mb-3">${titulo}</h2>
<div class="card border-0 shadow-sm form-angosto">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/tratamientos">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="guardar">
            <input type="hidden" name="id" value="<c:out value='${f.v.id}'/>">
            <div class="row g-3">
                <div class="col-md-8">
                    <label for="nombre" class="form-label">Nombre <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control ${not empty errores.nombre ? 'is-invalid' : ''}" id="nombre" name="nombre"
                           value="<c:out value='${f.v.nombre}'/>" maxlength="100" required
                           ${not empty errores.nombre ? 'aria-describedby="nombre-error"' : ''}>
                    <c:if test="${not empty errores.nombre}"><div id="nombre-error" class="invalid-feedback">${errores.nombre}</div></c:if>
                </div>
                <div class="col-md-4">
                    <label for="precio" class="form-label">Precio (S/) <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control text-end ${not empty errores.precio ? 'is-invalid' : ''}" id="precio" name="precio"
                           value="<c:out value='${f.v.precio}'/>" inputmode="decimal" maxlength="9" required placeholder="0.00"
                           ${not empty errores.precio ? 'aria-describedby="precio-error"' : ''}>
                    <c:if test="${not empty errores.precio}"><div id="precio-error" class="invalid-feedback">${errores.precio}</div></c:if>
                </div>
                <div class="col-12">
                    <label for="descripcion" class="form-label">Descripción</label>
                    <textarea class="form-control ${not empty errores.descripcion ? 'is-invalid' : ''}" id="descripcion" name="descripcion"
                              rows="2" maxlength="250" ${not empty errores.descripcion ? 'aria-describedby="descripcion-error"' : ''}><c:out value="${f.v.descripcion}"/></textarea>
                    <c:if test="${not empty errores.descripcion}"><div id="descripcion-error" class="invalid-feedback">${errores.descripcion}</div></c:if>
                </div>
            </div>
            <div class="d-flex gap-2 mt-4">
                <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i> Guardar</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/tratamientos">Cancelar</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
