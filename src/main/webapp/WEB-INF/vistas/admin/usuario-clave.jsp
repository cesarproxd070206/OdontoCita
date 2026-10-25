<c:set var="titulo" value="Cambiar contraseña"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="usuarios"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<h2 class="h5 mb-1">Cambiar contraseña</h2>
<p class="text-secondary mb-3">Cuenta <span class="font-monospace"><c:out value="${cuenta.username}"/></span> · <c:out value="${cuenta.rol.descripcion}"/></p>
<div class="card border-0 shadow-sm form-angosto">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/usuarios">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="clave">
            <input type="hidden" name="id" value="${cuenta.id}">
            <div class="row g-3">
                <div class="col-md-6">
                    <label for="clave" class="form-label">Contraseña nueva</label>
                    <input type="password" class="form-control ${not empty errores.clave ? 'is-invalid' : ''}" id="clave" name="clave"
                           maxlength="72" required autocomplete="new-password" aria-describedby="clave-ayuda${not empty errores.clave ? ' clave-error' : ''}">
                    <div id="clave-ayuda" class="form-text">Mínimo 8, con letras y números.</div>
                    <c:if test="${not empty errores.clave}"><div id="clave-error" class="invalid-feedback">${errores.clave}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="confirmar" class="form-label">Repetir contraseña</label>
                    <input type="password" class="form-control ${not empty errores.confirmar ? 'is-invalid' : ''}" id="confirmar" name="confirmar"
                           maxlength="72" required autocomplete="new-password" ${not empty errores.confirmar ? 'aria-describedby="confirmar-error"' : ''}>
                    <c:if test="${not empty errores.confirmar}"><div id="confirmar-error" class="invalid-feedback">${errores.confirmar}</div></c:if>
                </div>
            </div>
            <div class="d-flex gap-2 mt-4">
                <button type="submit" class="btn btn-odonto"><i class="bi bi-key" aria-hidden="true"></i> Cambiar contraseña</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/usuarios">Cancelar</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
