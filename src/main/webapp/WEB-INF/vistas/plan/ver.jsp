<c:set var="titulo" value="Plan de tratamiento"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="u" value="${sessionScope.usuario}"/>
<c:set var="siguiente" value="${p.siguienteCuota}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/planes">${u.odontologo ? 'Mis planes' : 'Planes'}</a></li>
        <li class="breadcrumb-item active" aria-current="page">Plan ${p.numeroTexto}</li>
    </ol>
</nav>

<div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-3">
    <div>
        <h1 class="h3 mb-1"><c:out value="${p.paciente.nombreCompleto}"/></h1>
        <p class="text-secondary mb-1">Plan ${p.numeroTexto} · <c:out value="${p.odontologo.nombreCompleto}"/> · armado el ${p.creadoEnTexto}</p>
        <%@ include file="/WEB-INF/plantilla/estado-plan.jspf" %>
    </div>
    <div class="d-flex flex-wrap gap-2">
        <c:if test="${puedeCobrar and not empty siguiente}">
            <a class="btn btn-odonto" href="${ctx}/planes?accion=cobrar&amp;id=${p.id}">
                <i class="bi bi-cash-coin" aria-hidden="true"></i> Cobrar cuota ${siguiente.numero}</a>
        </c:if>
        <a class="btn btn-outline-secondary" href="${ctx}/pacientes?accion=ver&amp;id=${p.paciente.id}">
            <i class="bi bi-person" aria-hidden="true"></i> Ficha del paciente</a>
    </div>
</div>

<c:if test="${p.anulado}">
    <div class="alert alert-secondary" role="note">
        <strong>Anulado</strong> el ${p.anuladoEnTexto} por <c:out value="${p.anuladoPor.nombreVisible}"/>:
        <c:out value="${p.motivoAnulacion}"/>
    </div>
</c:if>

<%-- Resumen del dinero --%>
<div class="row g-3 mb-3">
    <div class="col-sm-4">
        <div class="card border-0 shadow-sm h-100"><div class="card-body">
            <div class="small text-secondary">Total del plan</div>
            <div class="fs-4 fw-semibold">S/ <fmt:formatNumber value="${p.total}" minFractionDigits="2" maxFractionDigits="2"/></div>
            <div class="small text-secondary">en ${p.numeroCuotas += (p.numeroCuotas == 1 ? ' cuota' : ' cuotas')}</div>
        </div></div>
    </div>
    <div class="col-sm-4">
        <div class="card border-0 shadow-sm h-100"><div class="card-body">
            <div class="small text-secondary">Pagado</div>
            <div class="fs-4 fw-semibold">S/ <fmt:formatNumber value="${p.pagado}" minFractionDigits="2" maxFractionDigits="2"/></div>
            <div class="small text-secondary">${p.cuotasPagadas} de ${p.numeroCuotas} cuotas</div>
        </div></div>
    </div>
    <div class="col-sm-4">
        <div class="card border-0 shadow-sm h-100"><div class="card-body">
            <div class="small text-secondary">Saldo</div>
            <div class="fs-4 fw-semibold">S/ <fmt:formatNumber value="${p.saldo}" minFractionDigits="2" maxFractionDigits="2"/></div>
            <c:if test="${p.vigente and not empty siguiente}">
                <div class="small ${siguiente.isVencidaEl(hoy) ? 'text-danger fw-semibold' : 'text-secondary'}">
                    Próxima: cuota ${siguiente.numero}, ${(siguiente.isVencidaEl(hoy) ? 'vencida el ' : 'vence el ') += siguiente.venceTexto}</div>
            </c:if>
        </div></div>
    </div>
</div>

<c:if test="${verClinico}">
    <section class="card border-0 shadow-sm mb-3" aria-labelledby="titulo-diagnostico">
        <div class="card-body">
            <h2 class="h6 text-secondary mb-2" id="titulo-diagnostico">Diagnóstico</h2>
            <p class="small mb-0 texto-con-saltos"><c:out value="${empty p.diagnostico ? 'Sin diagnóstico escrito.' : p.diagnostico}"/></p>
        </div>
    </section>
</c:if>

<div class="row g-3">
    <%-- DETALLE 1: tratamientos, con lo que ya se hizo en las atenciones del plan --%>
    <div class="col-lg-6">
        <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-tratamientos">
            <div class="card-body pb-0">
                <h2 class="h6 text-secondary mb-0" id="titulo-tratamientos">Tratamientos y avance</h2>
            </div>
            <div class="table-responsive">
                <table class="table table-sm align-middle mb-0 mt-2">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Tratamiento</th>
                        <th scope="col" class="text-end">Hechos</th>
                        <th scope="col" class="text-end">Precio</th>
                        <th scope="col" class="text-end">Subtotal</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="d" items="${p.detalles}">
                        <c:set var="hechos" value="${empty realizado[d.tratamiento.id] ? 0 : realizado[d.tratamiento.id]}"/>
                        <tr>
                            <td><c:out value="${d.tratamiento.nombre}"/></td>
                            <td class="text-end text-nowrap">${hechos} de ${d.cantidad}
                                <c:if test="${hechos == d.cantidad}"><i class="bi bi-check-circle text-success" aria-label="completo"></i></c:if></td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${d.precioUnitario}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${d.subtotal}" minFractionDigits="2" maxFractionDigits="2"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                    <tfoot>
                    <tr>
                        <th scope="row" colspan="3" class="text-end">Total</th>
                        <td class="text-end text-nowrap fw-semibold">S/ <fmt:formatNumber value="${p.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    </tr>
                    </tfoot>
                </table>
            </div>
        </section>
    </div>

    <%-- DETALLE 2: cronograma de cuotas --%>
    <div class="col-lg-6">
        <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-cuotas">
            <div class="card-body pb-0">
                <h2 class="h6 text-secondary mb-0" id="titulo-cuotas">Cronograma de cuotas</h2>
            </div>
            <div class="table-responsive">
                <table class="table table-sm align-middle mb-0 mt-2">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">N.º</th>
                        <th scope="col">Vence</th>
                        <th scope="col" class="text-end">Monto</th>
                        <th scope="col">Estado</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="c" items="${p.cuotas}">
                        <tr>
                            <td>${c.numero}</td>
                            <td class="text-nowrap">${c.venceTexto}</td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${c.monto}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${c.pagada}">
                                        <span class="badge text-bg-success"><i class="bi bi-check-circle" aria-hidden="true"></i> Pagada</span>
                                        <c:if test="${verCobros}">
                                            <div class="small text-secondary">${c.pagadaEnTexto} · ${c.metodo.texto}<c:if test="${not empty c.referencia}"> · <span class="font-monospace"><c:out value="${c.referencia}"/></span></c:if>
                                                · <c:out value="${c.cobradoPor.nombreVisible}"/></div>
                                            <a class="small" href="${ctx}/planes?accion=constancia&amp;id=${p.id}&amp;cuota=${c.numero}" target="_blank" rel="noopener">
                                                <i class="bi bi-file-earmark-pdf" aria-hidden="true"></i> Constancia ${c.numeroConstancia}
                                                <span class="visually-hidden">de la cuota ${c.numero} (PDF, se abre en otra pestaña)</span></a>
                                        </c:if>
                                    </c:when>
                                    <c:when test="${p.anulado}"><span class="badge text-bg-secondary">Anulada</span></c:when>
                                    <c:when test="${c.isVencidaEl(hoy)}"><span class="badge text-bg-danger"><i class="bi bi-exclamation-circle" aria-hidden="true"></i> Vencida</span></c:when>
                                    <c:otherwise><span class="badge text-bg-light border">Por cobrar</span></c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </div>
</div>

<section class="card border-0 shadow-sm mt-3" aria-labelledby="titulo-atenciones">
    <div class="card-body">
        <h2 class="h6 text-secondary mb-2" id="titulo-atenciones">Atenciones dentro del plan</h2>
        <c:choose>
            <c:when test="${empty atenciones}">
                <p class="small text-secondary mb-0">Todavía no hay atenciones. El odontólogo las registra desde su agenda con «Atender dentro del plan».</p>
            </c:when>
            <c:otherwise>
                <ul class="list-unstyled small mb-0">
                    <c:forEach var="a" items="${atenciones}">
                        <li class="mb-1"><a href="${ctx}/atenciones?accion=ver&amp;id=${a.id}">${a.fechaHoraTexto}</a>
                            · cita del ${a.cita.fechaTexto} · valorizada en S/ <fmt:formatNumber value="${a.total}" minFractionDigits="2" maxFractionDigits="2"/></li>
                    </c:forEach>
                </ul>
                <p class="small text-secondary mt-2 mb-0">Estas atenciones no se cobran aparte: las paga el plan en sus cuotas.</p>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<c:if test="${puedeAnular}">
    <section class="card border-0 shadow-sm mt-3" aria-labelledby="titulo-anular">
        <div class="card-body">
            <h2 class="h6 mb-2" id="titulo-anular">Anular el plan</h2>
            <p class="small text-secondary">Solo mientras no tenga cuotas cobradas ni atenciones. El plan no se borra: queda como anulado.</p>
            <form method="post" action="${ctx}/planes" class="row g-2 align-items-end"
                  onsubmit="return confirm('¿Anular este plan? No se puede deshacer.');">
                <input type="hidden" name="_csrf" value="${csrf}">
                <input type="hidden" name="accion" value="anular">
                <input type="hidden" name="id" value="${p.id}">
                <div class="col-md-8">
                    <label for="motivo" class="form-label">Motivo</label>
                    <input type="text" class="form-control" id="motivo" name="motivo" minlength="3" maxlength="200" required>
                </div>
                <div class="col-md-4">
                    <button type="submit" class="btn btn-outline-danger w-100"><i class="bi bi-x-circle" aria-hidden="true"></i> Anular plan</button>
                </div>
            </form>
        </div>
    </section>
</c:if>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
