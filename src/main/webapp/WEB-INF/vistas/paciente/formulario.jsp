<c:set var="titulo" value="${f.nuevo ? 'Nuevo paciente' : 'Editar paciente'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="volver" value="${f.nuevo ? ctx.concat('/pacientes') : ctx.concat('/pacientes?accion=ver&id=').concat(f.id)}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/pacientes">Pacientes</a></li>
        <li class="breadcrumb-item active" aria-current="page">${titulo}</li>
    </ol>
</nav>
<h1 class="h3 mb-3">${titulo}</h1>

<c:if test="${not empty errores}">
    <div class="alert alert-danger" role="alert">
        <i class="bi bi-exclamation-circle" aria-hidden="true"></i> No se guardó: revisa los datos marcados en rojo.
    </div>
</c:if>

<div class="card border-0 shadow-sm">
    <div class="card-body">
        <form method="post" action="${ctx}/pacientes">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="guardar">
            <input type="hidden" name="id" value="<c:out value='${f.id}'/>">

            <div class="row g-3">
                <div class="col-sm-4">
                    <label for="dni" class="form-label">DNI <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control font-monospace ${not empty errores.dni ? 'is-invalid' : ''}" id="dni" name="dni"
                           value="<c:out value='${f.dni}'/>" inputmode="numeric" maxlength="8" pattern="[0-9]{8}" required
                           aria-describedby="dni-ayuda${not empty errores.dni ? ' dni-error' : ''}">
                    <div id="dni-ayuda" class="form-text">8 dígitos.</div>
                    <c:if test="${not empty errores.dni}"><div id="dni-error" class="invalid-feedback">${errores.dni}</div></c:if>
                </div>
                <div class="col-sm-8"></div>

                <div class="col-md-6">
                    <label for="nombres" class="form-label">Nombres <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control ${not empty errores.nombres ? 'is-invalid' : ''}" id="nombres" name="nombres"
                           value="<c:out value='${f.nombres}'/>" maxlength="80" required autocomplete="off"
                           ${not empty errores.nombres ? 'aria-describedby="nombres-error"' : ''}>
                    <c:if test="${not empty errores.nombres}"><div id="nombres-error" class="invalid-feedback">${errores.nombres}</div></c:if>
                </div>
                <div class="col-md-6">
                    <label for="apellidos" class="form-label">Apellidos <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="text" class="form-control ${not empty errores.apellidos ? 'is-invalid' : ''}" id="apellidos" name="apellidos"
                           value="<c:out value='${f.apellidos}'/>" maxlength="80" required autocomplete="off"
                           ${not empty errores.apellidos ? 'aria-describedby="apellidos-error"' : ''}>
                    <c:if test="${not empty errores.apellidos}"><div id="apellidos-error" class="invalid-feedback">${errores.apellidos}</div></c:if>
                </div>

                <div class="col-sm-6 col-md-4">
                    <label for="telefono" class="form-label">Celular</label>
                    <input type="tel" class="form-control ${not empty errores.telefono ? 'is-invalid' : ''}" id="telefono" name="telefono"
                           value="<c:out value='${f.telefono}'/>" inputmode="numeric" maxlength="9" pattern="9[0-9]{8}"
                           aria-describedby="telefono-ayuda${not empty errores.telefono ? ' telefono-error' : ''}">
                    <div id="telefono-ayuda" class="form-text">9 dígitos, empieza en 9.</div>
                    <c:if test="${not empty errores.telefono}"><div id="telefono-error" class="invalid-feedback">${errores.telefono}</div></c:if>
                </div>
                <div class="col-sm-6 col-md-4">
                    <label for="correo" class="form-label">Correo</label>
                    <input type="email" class="form-control ${not empty errores.correo ? 'is-invalid' : ''}" id="correo" name="correo"
                           value="<c:out value='${f.correo}'/>" maxlength="100"
                           ${not empty errores.correo ? 'aria-describedby="correo-error"' : ''}>
                    <c:if test="${not empty errores.correo}"><div id="correo-error" class="invalid-feedback">${errores.correo}</div></c:if>
                </div>
                <div class="col-sm-6 col-md-4">
                    <label for="fechaNacimiento" class="form-label">Fecha de nacimiento</label>
                    <input type="date" class="form-control ${not empty errores.fechaNacimiento ? 'is-invalid' : ''}" id="fechaNacimiento"
                           name="fechaNacimiento" value="<c:out value='${f.fechaNacimiento}'/>" min="1900-01-01" max="${hoyIso}"
                           ${not empty errores.fechaNacimiento ? 'aria-describedby="fecha-error"' : ''}>
                    <c:if test="${not empty errores.fechaNacimiento}"><div id="fecha-error" class="invalid-feedback">${errores.fechaNacimiento}</div></c:if>
                </div>

                <div class="col-12">
                    <label for="alergias" class="form-label">Alergias</label>
                    <textarea class="form-control ${not empty errores.alergias ? 'is-invalid' : ''}" id="alergias" name="alergias" rows="2"
                              maxlength="250" aria-describedby="alergias-ayuda${not empty errores.alergias ? ' alergias-error' : ''}"><c:out value="${f.alergias}"/></textarea>
                    <div id="alergias-ayuda" class="form-text">Medicamentos o materiales (por ejemplo, penicilina, látex). El odontólogo las verá antes de atender.</div>
                    <c:if test="${not empty errores.alergias}"><div id="alergias-error" class="invalid-feedback">${errores.alergias}</div></c:if>
                </div>
            </div>

            <div class="d-flex gap-2 mt-4">
                <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i> Guardar</button>
                <a class="btn btn-outline-secondary" href="${volver}">Cancelar</a>
            </div>
            <p class="small text-secondary mt-3 mb-0"><span class="text-danger" aria-hidden="true">*</span> Campos obligatorios.</p>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
