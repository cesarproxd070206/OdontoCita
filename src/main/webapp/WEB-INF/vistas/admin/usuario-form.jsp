<c:set var="titulo" value="Nuevo usuario"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="usuarios"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<h2 class="h5 mb-3">Nuevo usuario</h2>
<div class="card border-0 shadow-sm form-angosto">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/usuarios">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="crear">
            <div class="row g-3">
                <div class="col-12">
                    <label for="nombreCompleto" class="form-label">Nombre y apellidos <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control ${not empty errores.nombreCompleto ? 'is-invalid' : ''}" id="nombreCompleto" name="nombreCompleto"
                           value="<c:out value='${f.v.nombreCompleto}'/>" maxlength="120" required autocomplete="off"
                           aria-describedby="nombreCompleto-ayuda${not empty errores.nombreCompleto ? ' nombreCompleto-error' : ''}">
                    <div id="nombreCompleto-ayuda" class="form-text">De la persona que usará la cuenta. Sale en las constancias de cobro.</div>
                    <c:if test="${not empty errores.nombreCompleto}"><div id="nombreCompleto-error" class="invalid-feedback">${errores.nombreCompleto}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="username" class="form-label">Usuario <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control font-monospace ${not empty errores.username ? 'is-invalid' : ''}" id="username" name="username"
                           value="<c:out value='${f.v.username}'/>" maxlength="60" required autocomplete="off"
                           ${not empty errores.username ? 'aria-describedby="username-error"' : ''}>
                    <c:if test="${not empty errores.username}"><div id="username-error" class="invalid-feedback">${errores.username}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="rol" class="form-label">Rol <span class="text-danger" aria-hidden="true">*</span></label>
                    <select class="form-select ${not empty errores.rol ? 'is-invalid' : ''}" id="rol" name="rol" required
                            ${not empty errores.rol ? 'aria-describedby="rol-error"' : ''}>
                        <option value="">Elige…</option>
                        <option value="RECEPCION" ${f.v.rol == 'RECEPCION' ? 'selected' : ''}>Recepción</option>
                        <option value="ADMIN" ${f.v.rol == 'ADMIN' ? 'selected' : ''}>Administrador</option>
                    </select>
                    <c:if test="${not empty errores.rol}"><div id="rol-error" class="invalid-feedback">${errores.rol}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="clave" class="form-label">Contraseña <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="password" class="form-control ${not empty errores.clave ? 'is-invalid' : ''}" id="clave" name="clave"
                           maxlength="72" required autocomplete="new-password" aria-describedby="clave-ayuda${not empty errores.clave ? ' clave-error' : ''}">
                    <div id="clave-ayuda" class="form-text">Mínimo 8, con letras y números.</div>
                    <c:if test="${not empty errores.clave}"><div id="clave-error" class="invalid-feedback">${errores.clave}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="confirmar" class="form-label">Repetir contraseña <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="password" class="form-control ${not empty errores.confirmar ? 'is-invalid' : ''}" id="confirmar" name="confirmar"
                           maxlength="72" required autocomplete="new-password" ${not empty errores.confirmar ? 'aria-describedby="confirmar-error"' : ''}>
                    <c:if test="${not empty errores.confirmar}"><div id="confirmar-error" class="invalid-feedback">${errores.confirmar}</div></c:if>
                </div>
            </div>
            <div class="d-flex gap-2 mt-4">
                <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i> Crear usuario</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/usuarios">Cancelar</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
