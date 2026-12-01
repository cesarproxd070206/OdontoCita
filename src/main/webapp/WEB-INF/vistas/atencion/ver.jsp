<c:set var="titulo" value="Atención"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="u" value="${sessionScope.usuario}"/>
<c:set var="cita" value="${a.cita}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/atenciones">${u.odontologo ? 'Mis atenciones' : 'Atenciones'}</a></li>
        <li class="breadcrumb-item active" aria-current="page">Atención del ${cita.fechaTexto}</li>
    </ol>
</nav>

<div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-3">
    <div>
        <h1 class="h3 mb-1"><c:out value="${cita.paciente.nombreCompleto}"/></h1>
        <%@ include file="/WEB-INF/plantilla/estado-pago.jspf" %>
        <c:if test="${a.cubierta}">
            <div class="small text-secondary mt-1">Dentro del <a href="${ctx}/planes?accion=ver&amp;id=${a.plan.id}">plan ${a.plan.numeroTexto}</a>: la pagan sus cuotas, no se cobra aparte.</div>
        </c:if>
    </div>
    <div class="d-flex flex-wrap gap-2">
        <c:if test="${puedeCobrar}">
            <a class="btn btn-odonto" href="${ctx}/pagos?accion=cobrar&amp;atencion=${a.id}">
                <i class="bi bi-cash-coin" aria-hidden="true"></i> Cobrar</a>
        </c:if>
        <c:if test="${not empty pago}">
            <a class="btn btn-odonto" href="${ctx}/pagos?accion=constancia&amp;atencion=${a.id}" target="_blank" rel="noopener">
                <i class="bi bi-file-earmark-pdf" aria-hidden="true"></i> Constancia (PDF)
                <span class="visually-hidden">(se abre en otra pestaña)</span></a>
        </c:if>
        <c:if test="${puedeCorregir}">
            <a class="btn btn-outline-secondary" href="${ctx}/atenciones?accion=corregir&amp;id=${a.id}">
                <i class="bi bi-pencil" aria-hidden="true"></i> Corregir</a>
        </c:if>
        <a class="btn btn-outline-secondary" href="${ctx}/citas?fecha=${cita.fecha}">
            <i class="bi bi-calendar-week" aria-hidden="true"></i> Ver la agenda de ese día</a>
    </div>
</div>

<c:if test="${verClinico and not empty cita.paciente.alergias}">
    <div class="alert alert-warning d-flex gap-2" role="note">
        <i class="bi bi-exclamation-triangle-fill" aria-hidden="true"></i>
        <div><strong>Alergias:</strong> <c:out value="${cita.paciente.alergias}"/></div>
    </div>
</c:if>

<div class="row g-3">
    <div class="col-lg-4">
        <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-datos">
            <div class="card-body">
                <h2 class="h6 text-secondary mb-3" id="titulo-datos">Datos de la atención</h2>
                <dl class="row small mb-0">
                    <dt class="col-5 fw-normal text-secondary">Cita</dt>
                    <dd class="col-7">${cita.fechaTexto}, ${cita.horasTexto}</dd>
                    <dt class="col-5 fw-normal text-secondary">Odontólogo</dt>
                    <dd class="col-7"><c:out value="${cita.odontologo.nombreCompleto}"/></dd>
                    <dt class="col-5 fw-normal text-secondary">Registrada</dt>
                    <dd class="col-7">${a.fechaHoraTexto}</dd>
                    <dt class="col-5 fw-normal text-secondary">Motivo</dt>
                    <dd class="col-7 mb-0"><c:out value="${empty cita.motivo ? '—' : cita.motivo}"/></dd>
                </dl>
                <%-- Cobro: solo admin y recepción --%>
                <c:if test="${not empty pago}">
                    <h3 class="h6 text-secondary mt-4 mb-2">Cobro</h3>
                    <dl class="row small mb-0">
                        <dt class="col-5 fw-normal text-secondary">Constancia</dt>
                        <dd class="col-7">${pago.numero}</dd>
                        <dt class="col-5 fw-normal text-secondary">Cobrado</dt>
                        <dd class="col-7">${pago.fechaHoraTexto}</dd>
                        <dt class="col-5 fw-normal text-secondary">Medio</dt>
                        <dd class="col-7">${pago.metodo.texto}<c:if test="${not empty pago.referencia}"> · <span class="font-monospace"><c:out value="${pago.referencia}"/></span></c:if></dd>
                        <dt class="col-5 fw-normal text-secondary">Por</dt>
                        <dd class="col-7 mb-0"><c:out value="${pago.usuario.nombreVisible}"/></dd>
                    </dl>
                </c:if>
                <%-- Observaciones: dato clínico, solo para el odontólogo --%>
                <c:if test="${verClinico}">
                    <h3 class="h6 text-secondary mt-4 mb-2">Observaciones clínicas</h3>
                    <p class="small mb-0 texto-con-saltos"><c:out value="${empty a.observaciones ? 'Sin observaciones.' : a.observaciones}"/></p>
                </c:if>
            </div>
        </section>
    </div>

    <div class="col-lg-8">
        <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-tratamientos">
            <div class="card-body pb-0">
                <h2 class="h6 text-secondary mb-0" id="titulo-tratamientos">Tratamientos</h2>
            </div>
            <div class="table-responsive">
                <table class="table align-middle mb-0 mt-2">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Tratamiento</th>
                        <th scope="col" class="text-end">Cantidad</th>
                        <th scope="col" class="text-end">Precio</th>
                        <th scope="col" class="text-end">Subtotal</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="d" items="${a.detalles}">
                        <tr>
                            <td><c:out value="${d.tratamiento.nombre}"/></td>
                            <td class="text-end">${d.cantidad}</td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${d.precioUnitario}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${d.subtotal}" minFractionDigits="2" maxFractionDigits="2"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                    <tfoot>
                    <tr>
                        <th scope="row" colspan="3" class="text-end">Total</th>
                        <td class="text-end text-nowrap fw-semibold fs-5">S/ <fmt:formatNumber value="${a.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    </tr>
                    </tfoot>
                </table>
            </div>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
