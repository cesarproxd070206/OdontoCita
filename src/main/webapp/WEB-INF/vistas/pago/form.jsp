<c:set var="titulo" value="Cobrar atención"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="cita" value="${a.cita}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/pagos">Cobros</a></li>
        <li class="breadcrumb-item active" aria-current="page">Cobrar</li>
    </ol>
</nav>
<h1 class="h3 mb-3">Cobrar atención</h1>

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
    <%-- Resumen de lo que se cobra (sin datos clínicos) --%>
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
        <section class="card border-0 shadow-sm" aria-labelledby="titulo-cobro">
            <div class="card-body">
                <h2 class="h6 text-secondary mb-1" id="titulo-cobro">Total a cobrar</h2>
                <p class="display-6 fw-semibold mb-3" id="total-cobro" data-total="${a.total}">S/ <fmt:formatNumber value="${a.total}" minFractionDigits="2" maxFractionDigits="2"/></p>

                <form method="post" action="${ctx}/pagos" id="formCobro">
                    <input type="hidden" name="_csrf" value="${csrf}">
                    <input type="hidden" name="accion" value="guardar">
                    <input type="hidden" name="atencion" value="${a.id}">
                    <%-- El total que se está viendo: si el odontólogo lo corrige mientras tanto, no se cobra (RN08, T09) --%>
                    <input type="hidden" name="monto" value="${a.total}">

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

                    <%-- Solo ayuda para dar el vuelto en efectivo: no se guarda --%>
                    <div class="mb-3" id="grupo-vuelto" hidden>
                        <label for="recibido" class="form-label">Recibe (S/)</label>
                        <input type="number" class="form-control" id="recibido" min="0" step="0.10" inputmode="decimal" aria-describedby="vuelto">
                        <div class="form-text" id="vuelto" aria-live="polite"></div>
                    </div>

                    <button type="submit" class="btn btn-odonto w-100"><i class="bi bi-cash-coin" aria-hidden="true"></i> Registrar cobro</button>
                    <a class="btn btn-outline-secondary w-100 mt-2" href="${ctx}/pagos?accion=cuotas&amp;atencion=${a.id}">
                        <i class="bi bi-calendar3" aria-hidden="true"></i> Cobrar en cuotas</a>
                    <a class="btn btn-link w-100 mt-1" href="${ctx}/pagos">Volver sin cobrar</a>
                </form>
                <p class="small text-secondary mb-0 mt-2">El sistema solo registra el medio de pago; no procesa dinero.</p>
            </div>
        </section>
    </div>
</div>

<script src="${ctx}/assets/js/cobro.js" defer></script>
<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
