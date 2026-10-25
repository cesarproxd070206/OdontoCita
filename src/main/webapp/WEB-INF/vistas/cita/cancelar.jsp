<c:set var="titulo" value="Cancelar cita"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/citas?fecha=${cita.fecha}">Agenda</a></li>
        <li class="breadcrumb-item active" aria-current="page">${titulo}</li>
    </ol>
</nav>
<h1 class="h3 mb-3">${titulo}</h1>

<div class="card border-0 shadow-sm form-angosto">
    <div class="card-body">
        <dl class="row small mb-3">
            <dt class="col-sm-4 fw-normal text-secondary">Paciente</dt>
            <dd class="col-sm-8"><c:out value="${cita.paciente.nombreCompleto}"/></dd>
            <dt class="col-sm-4 fw-normal text-secondary">Odontólogo</dt>
            <dd class="col-sm-8"><c:out value="${cita.odontologo.nombreCompleto}"/></dd>
            <dt class="col-sm-4 fw-normal text-secondary">Fecha y hora</dt>
            <dd class="col-sm-8">${cita.fechaTexto}, ${cita.horasTexto}</dd>
            <dt class="col-sm-4 fw-normal text-secondary">Motivo de la cita</dt>
            <dd class="col-sm-8 mb-0"><c:out value="${empty cita.motivo ? '—' : cita.motivo}"/></dd>
        </dl>

        <form method="post" action="${ctx}/citas">
            <input type="hidden" name="_csrf" value="${csrf}">
            <input type="hidden" name="accion" value="cancelar">
            <input type="hidden" name="id" value="${cita.id}">
            <input type="hidden" name="volver" value="${cita.fecha}">
            <label for="motivo" class="form-label">¿Por qué se cancela? <span class="text-danger" aria-hidden="true">*</span></label>
            <textarea class="form-control ${not empty errores.motivo ? 'is-invalid' : ''}" id="motivo" name="motivo" rows="2"
                      minlength="3" maxlength="200" required
                      aria-describedby="motivo-ayuda${not empty errores.motivo ? ' motivo-error' : ''}"><c:out value="${f.v.motivo}"/></textarea>
            <div id="motivo-ayuda" class="form-text">Por ejemplo: el paciente pidió otra fecha. La hora queda libre para otra cita.</div>
            <c:if test="${not empty errores.motivo}"><div id="motivo-error" class="invalid-feedback">${fn:escapeXml(errores.motivo)}</div></c:if>

            <div class="d-flex gap-2 mt-3">
                <button type="submit" class="btn btn-danger"><i class="bi bi-x-circle" aria-hidden="true"></i> Cancelar la cita</button>
                <a class="btn btn-outline-secondary" href="${ctx}/citas?fecha=${cita.fecha}">Volver sin cambiar</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
