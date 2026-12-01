<c:set var="titulo" value="Cobrar en cuotas"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="cita" value="${a.cita}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/pagos">Cobros</a></li>
        <li class="breadcrumb-item"><a href="${ctx}/pagos?accion=cobrar&amp;atencion=${a.id}">Cobrar</a></li>
        <li class="breadcrumb-item active" aria-current="page">En cuotas</li>
    </ol>
</nav>
<h1 class="h3 mb-1">Cobrar en cuotas</h1>
<p class="text-secondary mb-3">La atención pasa a un plan con sus mismos tratamientos y precios. Las cuotas se cobran en
    <strong>Planes</strong>, en orden, y cada una tiene su constancia.</p>

<c:if test="${not empty errores}">
    <div class="alert alert-danger" role="alert">
        <i class="bi bi-exclamation-circle" aria-hidden="true"></i>
        <c:choose>
            <c:when test="${not empty errores.general}">${fn:escapeXml(errores.general)}</c:when>
            <c:otherwise>No se guardó: revisa los datos marcados en rojo.</c:otherwise>
        </c:choose>
    </div>
</c:if>

<div class="row g-3">
    <%-- Resumen de lo que se pasa a cuotas (sin datos clínicos) --%>
    <div class="col-lg-7">
        <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-resumen">
            <div class="card-body pb-0">
                <h2 class="h6 text-secondary mb-2" id="titulo-resumen">Atención</h2>
                <dl class="row small mb-0">
                    <dt class="col-sm-4 fw-normal text-secondary">Paciente</dt>
                    <dd class="col-sm-8"><c:out value="${cita.paciente.nombreCompleto}"/><span class="text-secondary"> · DNI ${cita.paciente.dni}</span></dd>
                    <dt class="col-sm-4 fw-normal text-secondary">Odontólogo</dt>
                    <dd class="col-sm-8"><c:out value="${cita.odontologo.nombreCompleto}"/></dd>
                    <dt class="col-sm-4 fw-normal text-secondary">Cita</dt>
                    <dd class="col-sm-8">${cita.fechaTexto}, ${cita.horasTexto}</dd>
                </dl>
            </div>
            <div class="table-responsive">
                <table class="table table-sm align-middle mb-0 mt-2">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Tratamiento</th>
                        <th scope="col" class="text-end">Cant.</th>
                        <th scope="col" class="text-end">Subtotal</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="d" items="${a.detalles}">
                        <tr>
                            <td><c:out value="${d.tratamiento.nombre}"/></td>
                            <td class="text-end">${d.cantidad}</td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${d.subtotal}" minFractionDigits="2" maxFractionDigits="2"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </div>

    <div class="col-lg-5">
        <section class="card border-0 shadow-sm" aria-labelledby="titulo-cuotas">
            <div class="card-body">
                <h2 class="h6 text-secondary mb-1" id="titulo-cuotas">Total a repartir</h2>
                <p class="display-6 fw-semibold mb-3">S/ <fmt:formatNumber value="${a.total}" minFractionDigits="2" maxFractionDigits="2"/></p>
                <%-- plan.js calcula las cuotas con este total en céntimos (solo ayuda: el servidor las vuelve a calcular) --%>
                <div id="detalle" data-centimos="<fmt:formatNumber value='${a.total * 100}' groupingUsed='false' maxFractionDigits='0'/>" hidden></div>

                <form method="post" action="${ctx}/pagos">
                    <input type="hidden" name="_csrf" value="${csrf}">
                    <input type="hidden" name="accion" value="cuotas">
                    <input type="hidden" name="atencion" value="${a.id}">
                    <%-- El total que se está viendo: si el odontólogo corrige la atención mientras tanto, no se pasa a cuotas --%>
                    <input type="hidden" name="monto" value="${a.total}">

                    <div class="mb-3">
                        <label for="cuotas" class="form-label">Número de cuotas <span class="text-danger" aria-hidden="true">*</span></label>
                        <input type="number" class="form-control ${not empty errores.cuotas ? 'is-invalid' : ''}" id="cuotas" name="cuotas"
                               value="<c:out value='${f.v.cuotas}'/>" min="${minCuotas}" max="${maxCuotas}" step="1" inputmode="numeric" required
                               aria-describedby="resumen-cuotas${not empty errores.cuotas ? ' cuotas-error' : ''}">
                        <c:if test="${not empty errores.cuotas}"><div id="cuotas-error" class="invalid-feedback">${fn:escapeXml(errores.cuotas)}</div></c:if>
                        <p class="form-text fw-semibold mb-0" id="resumen-cuotas" aria-live="polite"></p>
                    </div>
                    <div class="mb-3">
                        <label for="primeraCuota" class="form-label">Vence la primera <span class="text-danger" aria-hidden="true">*</span></label>
                        <input type="date" class="form-control ${not empty errores.primeraCuota ? 'is-invalid' : ''}" id="primeraCuota" name="primeraCuota"
                               value="<c:out value='${f.v.primeraCuota}'/>" min="${hoy}" max="${ultimoDia}" required
                               aria-describedby="primera-ayuda${not empty errores.primeraCuota ? ' primeraCuota-error' : ''}">
                        <div id="primera-ayuda" class="form-text">Si vence hoy, se puede cobrar al momento. Las demás vencen cada mes.</div>
                        <c:if test="${not empty errores.primeraCuota}"><div id="primeraCuota-error" class="invalid-feedback">${fn:escapeXml(errores.primeraCuota)}</div></c:if>
                    </div>

                    <button type="submit" class="btn btn-odonto w-100"><i class="bi bi-calendar3" aria-hidden="true"></i> Pasar a cuotas</button>
                    <a class="btn btn-link w-100 mt-1" href="${ctx}/pagos?accion=cobrar&amp;atencion=${a.id}">Volver al cobro normal</a>
                </form>
            </div>
        </section>
    </div>
</div>

<script src="${ctx}/assets/js/plan.js" defer></script>
<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
