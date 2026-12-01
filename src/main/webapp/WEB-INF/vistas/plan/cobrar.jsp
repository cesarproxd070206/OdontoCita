<c:set var="titulo" value="Cobrar cuota"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/planes">Planes</a></li>
        <li class="breadcrumb-item"><a href="${ctx}/planes?accion=ver&amp;id=${p.id}">Plan ${p.numeroTexto}</a></li>
        <li class="breadcrumb-item active" aria-current="page">Cobrar cuota</li>
    </ol>
</nav>
<h1 class="h3 mb-3">Cobrar cuota ${cuota.numero} de ${p.numeroCuotas}</h1>

<c:if test="${not empty errores}">
    <div class="alert alert-danger" role="alert">
        <i class="bi bi-exclamation-circle" aria-hidden="true"></i>
        <c:choose>
            <c:when test="${not empty errores.general}">${fn:escapeXml(errores.general)}</c:when>
            <c:otherwise>No se cobró: revisa los datos marcados en rojo.</c:otherwise>
        </c:choose>
    </div>
</c:if>

<div class="row g-3">
    <div class="col-lg-7">
        <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-resumen">
            <div class="card-body">
                <h2 class="h6 text-secondary mb-2" id="titulo-resumen">Plan</h2>
                <dl class="row small mb-0">
                    <dt class="col-sm-4 fw-normal text-secondary">Paciente</dt>
                    <dd class="col-sm-8"><c:out value="${p.paciente.nombreCompleto}"/><span class="text-secondary"> · DNI ${p.paciente.dni}</span></dd>
                    <dt class="col-sm-4 fw-normal text-secondary">Odontólogo</dt>
                    <dd class="col-sm-8"><c:out value="${p.odontologo.nombreCompleto}"/></dd>
                    <dt class="col-sm-4 fw-normal text-secondary">Total del plan</dt>
                    <dd class="col-sm-8">S/ <fmt:formatNumber value="${p.total}" minFractionDigits="2" maxFractionDigits="2"/></dd>
                    <dt class="col-sm-4 fw-normal text-secondary">Pagado hasta hoy</dt>
                    <dd class="col-sm-8">S/ <fmt:formatNumber value="${p.pagado}" minFractionDigits="2" maxFractionDigits="2"/> (${p.cuotasPagadas} de ${p.numeroCuotas} cuotas)</dd>
                    <dt class="col-sm-4 fw-normal text-secondary">Esta cuota</dt>
                    <dd class="col-sm-8 mb-0">N.º ${cuota.numero}, ${(cuota.isVencidaEl(hoy) ? 'vencida el ' : 'vence el ') += cuota.venceTexto}
                        <c:if test="${cuota.isVencidaEl(hoy)}"><span class="badge text-bg-danger ms-1">Vencida</span></c:if></dd>
                </dl>
                <p class="small text-secondary mt-3 mb-0">Las cuotas se cobran en orden: primero la de menor número.</p>
            </div>
        </section>
    </div>

    <div class="col-lg-5">
        <section class="card border-0 shadow-sm" aria-labelledby="titulo-cobro">
            <div class="card-body">
                <h2 class="h6 text-secondary mb-1" id="titulo-cobro">Monto de la cuota</h2>
                <p class="display-6 fw-semibold mb-3" id="total-cobro" data-total="${cuota.monto}">S/ <fmt:formatNumber value="${cuota.monto}" minFractionDigits="2" maxFractionDigits="2"/></p>

                <form method="post" action="${ctx}/planes" id="formCobro">
                    <input type="hidden" name="_csrf" value="${csrf}">
                    <input type="hidden" name="accion" value="cobrar">
                    <input type="hidden" name="plan" value="${p.id}">
                    <%-- La cuota que se está viendo: si otra persona la cobra mientras tanto, no se cobra la siguiente por error --%>
                    <input type="hidden" name="cuota" value="${cuota.numero}">
                    <input type="hidden" name="monto" value="${cuota.monto}">

                    <fieldset class="mb-3" ${not empty errores.metodo ? 'aria-describedby="metodo-error"' : ''}>
                        <legend class="form-label fs-6 mb-2">¿Cómo pagó? <span class="text-danger" aria-hidden="true">*</span></legend>
                        <c:forEach var="m" items="${metodos}">
                            <div class="form-check">
                                <input class="form-check-input ${not empty errores.metodo ? 'is-invalid' : ''}" type="radio" name="metodo"
                                       id="metodo-${m}" value="${m}" data-con-referencia="${m.conReferencia}" ${f.v.metodo == m.name() ? 'checked' : ''} required>
                                <label class="form-check-label" for="metodo-${m}">${m.texto}</label>
                            </div>
                        </c:forEach>
                        <c:if test="${not empty errores.metodo}"><div id="metodo-error" class="invalid-feedback d-block">${fn:escapeXml(errores.metodo)}</div></c:if>
                    </fieldset>

                    <div class="mb-3" id="grupo-referencia">
                        <label for="referencia" class="form-label">N.º de operación</label>
                        <input type="text" class="form-control font-monospace ${not empty errores.referencia ? 'is-invalid' : ''}" id="referencia" name="referencia"
                               value="<c:out value='${f.v.referencia}'/>" maxlength="30" autocomplete="off"
                               aria-describedby="referencia-ayuda${not empty errores.referencia ? ' referencia-error' : ''}">
                        <div id="referencia-ayuda" class="form-text">Solo para Yape/Plin o tarjeta: el número que sale en la app o en el voucher.</div>
                        <c:if test="${not empty errores.referencia}"><div id="referencia-error" class="invalid-feedback">${fn:escapeXml(errores.referencia)}</div></c:if>
                    </div>

                    <div class="mb-3" id="grupo-vuelto" hidden>
                        <label for="recibido" class="form-label">Recibe (S/)</label>
                        <input type="number" class="form-control" id="recibido" min="0" step="0.10" inputmode="decimal" aria-describedby="vuelto">
                        <div class="form-text" id="vuelto" aria-live="polite"></div>
                    </div>

                    <button type="submit" class="btn btn-odonto w-100"><i class="bi bi-cash-coin" aria-hidden="true"></i> Registrar cobro de la cuota</button>
                    <a class="btn btn-link w-100 mt-1" href="${ctx}/planes?accion=ver&amp;id=${p.id}">Volver sin cobrar</a>
                </form>
                <p class="small text-secondary mb-0 mt-2">El sistema solo registra el medio de pago; no procesa dinero.</p>
            </div>
        </section>
    </div>
</div>

<script src="${ctx}/assets/js/cobro.js" defer></script>
<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
