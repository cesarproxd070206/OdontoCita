<c:set var="titulo" value="${f.nuevo ? 'Nuevo odontólogo' : 'Editar odontólogo'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="odontologos"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<h2 class="h5 mb-3">${titulo}</h2>
<c:if test="${not empty errores}">
    <div class="alert alert-danger" role="alert"><i class="bi bi-exclamation-circle" aria-hidden="true"></i> No se guardó: revisa los datos marcados.</div>
</c:if>
<div class="card border-0 shadow-sm form-mediano">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/odontologos">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="guardar">
            <input type="hidden" name="id" value="<c:out value='${f.v.id}'/>">
            <div class="row g-3">
                <div class="col-md-6">
                    <label for="nombres" class="form-label">Nombres <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control ${not empty errores.nombres ? 'is-invalid' : ''}" id="nombres" name="nombres"
                           value="<c:out value='${f.v.nombres}'/>" maxlength="80" required ${not empty errores.nombres ? 'aria-describedby="nombres-error"' : ''}>
                    <c:if test="${not empty errores.nombres}"><div id="nombres-error" class="invalid-feedback">${errores.nombres}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="apellidos" class="form-label">Apellidos <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control ${not empty errores.apellidos ? 'is-invalid' : ''}" id="apellidos" name="apellidos"
                           value="<c:out value='${f.v.apellidos}'/>" maxlength="80" required ${not empty errores.apellidos ? 'aria-describedby="apellidos-error"' : ''}>
                    <c:if test="${not empty errores.apellidos}"><div id="apellidos-error" class="invalid-feedback">${errores.apellidos}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="cop" class="form-label">Colegiatura (COP) <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control font-monospace ${not empty errores.cop ? 'is-invalid' : ''}" id="cop" name="cop"
                           value="<c:out value='${f.v.cop}'/>" maxlength="20" required placeholder="COP-12345"
                           aria-describedby="cop-ayuda${not empty errores.cop ? ' cop-error' : ''}">
                    <div id="cop-ayuda" class="form-text">Colegio Odontológico del Perú. Basta con el número.</div>
                    <c:if test="${not empty errores.cop}"><div id="cop-error" class="invalid-feedback">${errores.cop}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="especialidad" class="form-label">Especialidad <span class="text-danger" aria-hidden="true">*</span></label>
                    <select class="form-select ${not empty errores.especialidad ? 'is-invalid' : ''}" id="especialidad" name="especialidad" required
                            ${not empty errores.especialidad ? 'aria-describedby="especialidad-error"' : ''}>
                        <option value="">Elige…</option>
                        <c:forEach var="e" items="${especialidades}">
                            <option value="${e.id}" ${f.v.especialidad == e.id.toString() ? 'selected' : ''}><c:out value="${e.nombre}"/></option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty errores.especialidad}"><div id="especialidad-error" class="invalid-feedback">${errores.especialidad}</div></c:if>
                </div>

                <div class="col-12"><hr class="my-1"><h3 class="h6 text-secondary mb-0">Cuenta de acceso</h3></div>
                <c:choose>
                    <c:when test="${f.nuevo}">
                        <div class="col-md-4">
                            <label for="username" class="form-label">Usuario <span class="text-danger" aria-hidden="true">*</span></label>
                            <input type="text" class="form-control font-monospace ${not empty errores.username ? 'is-invalid' : ''}" id="username" name="username"
                                   value="<c:out value='${f.v.username}'/>" maxlength="60" required autocomplete="off" placeholder="dr.apellido"
                                   ${not empty errores.username ? 'aria-describedby="username-error"' : ''}>
                            <c:if test="${not empty errores.username}"><div id="username-error" class="invalid-feedback">${errores.username}</div></c:if>
                        </div>
                        <div class="col-md-4">
                            <label for="clave" class="form-label">Contraseña inicial <span class="text-danger" aria-hidden="true">*</span></label>
                            <input type="password" class="form-control ${not empty errores.clave ? 'is-invalid' : ''}" id="clave" name="clave"
                                   maxlength="72" required autocomplete="new-password" aria-describedby="clave-ayuda${not empty errores.clave ? ' clave-error' : ''}">
                            <div id="clave-ayuda" class="form-text">Mínimo 8, con letras y números.</div>
                            <c:if test="${not empty errores.clave}"><div id="clave-error" class="invalid-feedback">${errores.clave}</div></c:if>
                        </div>
                        <div class="col-md-4">
                            <label for="confirmar" class="form-label">Repetir contraseña <span class="text-danger" aria-hidden="true">*</span></label>
                            <input type="password" class="form-control ${not empty errores.confirmar ? 'is-invalid' : ''}" id="confirmar" name="confirmar"
                                   maxlength="72" required autocomplete="new-password" ${not empty errores.confirmar ? 'aria-describedby="confirmar-error"' : ''}>
                            <c:if test="${not empty errores.confirmar}"><div id="confirmar-error" class="invalid-feedback">${errores.confirmar}</div></c:if>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="col-12 small text-secondary">
                            Usuario: <span class="font-monospace"><c:out value="${f.v.username}"/></span>.
                            La contraseña se cambia desde <a href="${ctx}/admin/usuarios">Usuarios</a>.
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
            <div class="d-flex gap-2 mt-4">
                <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i> Guardar</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/odontologos">Cancelar</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
