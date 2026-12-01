<c:set var="titulo" value="${f.nueva ? 'Registrar atención' : 'Corregir atención'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <c:choose>
            <c:when test="${f.nueva}"><li class="breadcrumb-item"><a href="${ctx}/citas?fecha=${cita.fecha}">Mi agenda</a></li></c:when>
            <c:otherwise><li class="breadcrumb-item"><a href="${ctx}/atenciones">Mis atenciones</a></li></c:otherwise>
        </c:choose>
        <li class="breadcrumb-item active" aria-current="page">${titulo}</li>
    </ol>
</nav>
<h1 class="h3 mb-3">${titulo}</h1>

<c:if test="${not empty errores}">
    <div class="alert alert-danger" role="alert">
        <i class="bi bi-exclamation-circle" aria-hidden="true"></i>
        <c:choose>
            <c:when test="${not empty errores.general}">${fn:escapeXml(errores.general)}</c:when>
            <c:otherwise>No se guardó: revisa los datos marcados en rojo.</c:otherwise>
        </c:choose>
    </div>
</c:if>

<%-- MAESTRO: datos de la cita (no se editan aquí) --%>
<section class="card border-0 shadow-sm mb-3" aria-labelledby="titulo-cita">
    <div class="card-body">
        <h2 class="h6 text-secondary mb-2" id="titulo-cita">Cita</h2>
        <dl class="row small mb-0">
            <dt class="col-sm-3 fw-normal text-secondary">Paciente</dt>
            <dd class="col-sm-9"><c:out value="${cita.paciente.nombreCompleto}"/><span class="text-secondary"> · DNI ${cita.paciente.dni}</span></dd>
            <dt class="col-sm-3 fw-normal text-secondary">Fecha y hora</dt>
            <dd class="col-sm-9">${cita.fechaTexto}, ${cita.horasTexto}</dd>
            <dt class="col-sm-3 fw-normal text-secondary">Motivo</dt>
            <dd class="col-sm-9 mb-0"><c:out value="${empty cita.motivo ? '—' : cita.motivo}"/></dd>
        </dl>
        <c:if test="${not empty cita.paciente.alergias}">
            <div class="alert alert-warning d-flex gap-2 mt-3 mb-0 py-2" role="note">
                <i class="bi bi-exclamation-triangle-fill" aria-hidden="true"></i>
                <div><strong>Alergias:</strong> <c:out value="${cita.paciente.alergias}"/></div>
            </div>
        </c:if>
    </div>
</section>

<%-- Plan de tratamiento: la atención dentro de un plan no se cobra aparte --%>
<c:choose>
    <c:when test="${not empty plan}">
        <div class="alert alert-info d-flex flex-wrap justify-content-between align-items-center gap-2" role="note">
            <div><i class="bi bi-journal-medical" aria-hidden="true"></i> Atención dentro del <strong>plan ${plan.numeroTexto}</strong>:
                solo sus tratamientos, con el precio del plan. No se cobra aparte.</div>
            <c:if test="${f.nueva}">
                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/atenciones?accion=registrar&amp;cita=${cita.id}">Atender fuera del plan</a>
            </c:if>
        </div>
    </c:when>
    <c:when test="${not empty planes}">
        <div class="alert alert-light border d-flex flex-wrap justify-content-between align-items-center gap-2" role="note">
            <div><i class="bi bi-journal-medical" aria-hidden="true"></i> Este paciente tiene ${fn:length(planes) == 1 ? 'un plan' : 'planes'} de tratamiento contigo.</div>
            <div class="d-flex flex-wrap gap-2">
                <c:forEach var="pl" items="${planes}">
                    <a class="btn btn-sm btn-odonto" href="${ctx}/atenciones?accion=registrar&amp;cita=${cita.id}&amp;plan=${pl.id}">Atender dentro del plan ${pl.numeroTexto}</a>
                </c:forEach>
            </div>
        </div>
    </c:when>
</c:choose>

<form method="post" action="${ctx}/atenciones">
    <input type="hidden" name="_csrf" value="${csrf}">
    <input type="hidden" name="accion" value="guardar">
    <input type="hidden" name="plan" value="<c:out value='${f.plan}'/>">
    <input type="hidden" name="id" value="<c:out value='${f.id}'/>">
    <input type="hidden" name="cita" value="<c:out value='${f.cita}'/>">
    <input type="hidden" name="version" value="<c:out value='${f.version}'/>">

    <%-- DETALLE: una fila por tratamiento. Se agregan y quitan filas sin recargar la página --%>
    <section class="card border-0 shadow-sm mb-3" aria-labelledby="titulo-detalle">
        <div class="card-body pb-2">
            <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                <h2 class="h6 mb-0" id="titulo-detalle">Tratamientos realizados</h2>
                <button type="button" class="btn btn-sm btn-outline-primary" id="agregar-fila" hidden>
                    <i class="bi bi-plus-lg" aria-hidden="true"></i> Agregar tratamiento</button>
            </div>
            <c:if test="${not empty errores.filas}">
                <div class="alert alert-danger py-2 small" id="filas-error" role="alert">${fn:escapeXml(errores.filas)}</div>
            </c:if>
            <div class="table-responsive">
                <table class="table table-sm align-middle mb-0" id="detalle"
                       ${not empty errores.filas ? 'aria-describedby="filas-error"' : ''}>
                    <thead>
                    <tr>
                        <th scope="col">Tratamiento</th>
                        <th scope="col" class="col-cantidad">Cantidad</th>
                        <th scope="col" class="text-end">Subtotal</th>
                        <th scope="col"><span class="visually-hidden">Quitar</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="fila" items="${filas}">
                        <tr class="fila-detalle">
                            <td>
                                <select name="tratamiento" class="form-select form-select-sm" aria-label="Tratamiento">
                                    <option value="">Elige…</option>
                                    <c:forEach var="t" items="${tratamientos}">
                                        <c:set var="precio" value="${precios[t.id.toString()]}"/>
                                        <option value="${t.id}" data-precio="${precio}" ${fila.tratamiento == t.id.toString() ? 'selected' : ''}>
                                            <c:out value="${t.nombre}"/> · S/ <fmt:formatNumber value="${precio}" minFractionDigits="2" maxFractionDigits="2"/><c:if test="${not empty quedan}"> · quedan ${quedan[t.id.toString()]}</c:if></option>
                                    </c:forEach>
                                </select>
                            </td>
                            <td>
                                <input type="number" name="cantidad" class="form-control form-control-sm text-end" aria-label="Cantidad"
                                       value="${fn:escapeXml(fila.cantidad)}" min="1" max="32" step="1" inputmode="numeric">
                            </td>
                            <td class="text-end text-nowrap" data-subtotal>—</td>
                            <td class="text-end">
                                <button type="button" class="btn btn-sm btn-outline-danger" data-quitar aria-label="Quitar este tratamiento">
                                    <i class="bi bi-trash" aria-hidden="true"></i></button>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                    <tfoot>
                    <tr>
                        <th scope="row" colspan="2" class="text-end">Total</th>
                        <td class="text-end text-nowrap fw-semibold"><output id="total" aria-live="polite">—</output></td>
                        <td></td>
                    </tr>
                    </tfoot>
                </table>
            </div>
            <p class="small text-secondary mt-2 mb-0" id="aviso-filas" aria-live="polite">
                Si repites un tratamiento, se suman sus cantidades. El total final lo calcula el sistema al guardar.
                <c:if test="${not f.nueva}">Los tratamientos que ya estaban conservan su precio del día en que se registraron.</c:if>
            </p>
        </div>
    </section>

    <section class="card border-0 shadow-sm mb-3">
        <div class="card-body">
            <label for="observaciones" class="form-label">Observaciones clínicas</label>
            <textarea class="form-control ${not empty errores.observaciones ? 'is-invalid' : ''}" id="observaciones" name="observaciones"
                      rows="3" maxlength="500" aria-describedby="observaciones-ayuda${not empty errores.observaciones ? ' observaciones-error' : ''}"><c:out value="${f.observaciones}"/></textarea>
            <div id="observaciones-ayuda" class="form-text">Solo las ve el odontólogo; recepción y el administrador no.</div>
            <c:if test="${not empty errores.observaciones}"><div id="observaciones-error" class="invalid-feedback">${fn:escapeXml(errores.observaciones)}</div></c:if>
        </div>
    </section>

    <div class="d-flex gap-2">
        <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i>
            ${f.nueva ? 'Registrar atención' : 'Guardar corrección'}</button>
        <a class="btn btn-outline-secondary" href="${f.nueva ? ctx += '/citas?fecha=' += cita.fecha : ctx += '/atenciones?accion=ver&amp;id=' += f.id}">Volver</a>
    </div>
</form>

<script src="${ctx}/assets/js/atencion.js" defer></script>
<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
