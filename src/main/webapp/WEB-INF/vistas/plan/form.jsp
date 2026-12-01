<c:set var="titulo" value="Nuevo plan de tratamiento"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/pacientes?accion=ver&amp;id=${paciente.id}"><c:out value="${paciente.nombreCompleto}"/></a></li>
        <li class="breadcrumb-item active" aria-current="page">Nuevo plan</li>
    </ol>
</nav>
<h1 class="h3 mb-1">${titulo}</h1>
<p class="text-secondary mb-3"><c:out value="${paciente.nombreCompleto}"/> · DNI ${paciente.dni}</p>

<c:if test="${not empty errores}">
    <div class="alert alert-danger" role="alert">
        <i class="bi bi-exclamation-circle" aria-hidden="true"></i>
        <c:choose>
            <c:when test="${not empty errores.general}">${fn:escapeXml(errores.general)}</c:when>
            <c:otherwise>No se guardó: revisa los datos marcados en rojo.</c:otherwise>
        </c:choose>
    </div>
</c:if>

<c:if test="${not empty paciente.alergias}">
    <div class="alert alert-warning d-flex gap-2 py-2" role="note">
        <i class="bi bi-exclamation-triangle-fill" aria-hidden="true"></i>
        <div><strong>Alergias:</strong> <c:out value="${paciente.alergias}"/></div>
    </div>
</c:if>

<form method="post" action="${ctx}/planes">
    <input type="hidden" name="_csrf" value="${csrf}">
    <input type="hidden" name="accion" value="guardar">
    <input type="hidden" name="paciente" value="<c:out value='${f.paciente}'/>">

    <%-- DETALLE 1: tratamientos presupuestados (mismo componente que la atención) --%>
    <section class="card border-0 shadow-sm mb-3" aria-labelledby="titulo-detalle">
        <div class="card-body pb-2">
            <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                <h2 class="h6 mb-0" id="titulo-detalle">Tratamientos del plan</h2>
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
                        <th scope="col" class="col-cantidad">Veces</th>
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
                                            <c:out value="${t.nombre}"/> · S/ <fmt:formatNumber value="${precio}" minFractionDigits="2" maxFractionDigits="2"/></option>
                                    </c:forEach>
                                </select>
                            </td>
                            <td>
                                <input type="number" name="cantidad" class="form-control form-control-sm text-end" aria-label="Veces"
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
                        <th scope="row" colspan="2" class="text-end">Total del plan</th>
                        <td class="text-end text-nowrap fw-semibold"><output id="total" aria-live="polite">—</output></td>
                        <td></td>
                    </tr>
                    </tfoot>
                </table>
            </div>
            <p class="small text-secondary mt-2 mb-0" id="aviso-filas" aria-live="polite">
                Se guarda el precio de hoy de cada tratamiento: si después cambia en el catálogo, el plan no cambia.
            </p>
        </div>
    </section>

    <%-- DETALLE 2: cuotas (las calcula el servidor al guardar) --%>
    <section class="card border-0 shadow-sm mb-3" aria-labelledby="titulo-cuotas">
        <div class="card-body">
            <h2 class="h6 mb-3" id="titulo-cuotas">Forma de pago</h2>
            <div class="row g-3">
                <div class="col-sm-4">
                    <label for="cuotas" class="form-label">Número de cuotas <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="number" class="form-control ${not empty errores.cuotas ? 'is-invalid' : ''}" id="cuotas" name="cuotas"
                           value="<c:out value='${f.cuotas}'/>" min="1" max="${maxCuotas}" step="1" inputmode="numeric" required
                           aria-describedby="resumen-cuotas${not empty errores.cuotas ? ' cuotas-error' : ''}">
                    <c:if test="${not empty errores.cuotas}"><div id="cuotas-error" class="invalid-feedback">${fn:escapeXml(errores.cuotas)}</div></c:if>
                </div>
                <div class="col-sm-4">
                    <label for="primeraCuota" class="form-label">Vence la primera <span class="text-danger" aria-hidden="true">*</span></label>
                    <input type="date" class="form-control ${not empty errores.primeraCuota ? 'is-invalid' : ''}" id="primeraCuota" name="primeraCuota"
                           value="<c:out value='${f.primeraCuota}'/>" min="${hoy}" max="${ultimoDia}" required
                           aria-describedby="primera-ayuda${not empty errores.primeraCuota ? ' primeraCuota-error' : ''}">
                    <div id="primera-ayuda" class="form-text">Las demás vencen cada mes, el mismo día.</div>
                    <c:if test="${not empty errores.primeraCuota}"><div id="primeraCuota-error" class="invalid-feedback">${fn:escapeXml(errores.primeraCuota)}</div></c:if>
                </div>
                <div class="col-sm-4 d-flex align-items-center">
                    <p class="mb-0 fw-semibold" id="resumen-cuotas" aria-live="polite"></p>
                </div>
            </div>
        </div>
    </section>

    <section class="card border-0 shadow-sm mb-3">
        <div class="card-body">
            <label for="diagnostico" class="form-label">Diagnóstico</label>
            <textarea class="form-control ${not empty errores.diagnostico ? 'is-invalid' : ''}" id="diagnostico" name="diagnostico"
                      rows="3" maxlength="500" aria-describedby="diagnostico-ayuda${not empty errores.diagnostico ? ' diagnostico-error' : ''}"><c:out value="${f.diagnostico}"/></textarea>
            <div id="diagnostico-ayuda" class="form-text">Dato clínico: solo lo ves tú; recepción y el administrador no.</div>
            <c:if test="${not empty errores.diagnostico}"><div id="diagnostico-error" class="invalid-feedback">${fn:escapeXml(errores.diagnostico)}</div></c:if>
        </div>
    </section>

    <div class="d-flex gap-2">
        <button type="submit" class="btn btn-odonto"><i class="bi bi-check-lg" aria-hidden="true"></i> Crear plan</button>
        <a class="btn btn-outline-secondary" href="${ctx}/pacientes?accion=ver&amp;id=${paciente.id}">Volver</a>
    </div>
</form>

<script src="${ctx}/assets/js/atencion.js" defer></script>
<script src="${ctx}/assets/js/plan.js" defer></script>
<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
