<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<fmt:setLocale value="es_PE"/>
<layout:privateLayout title="Ficha de atención" section="atenciones">
    <a class="oc-action-link" href="<c:url value='/atenciones'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a Atenciones</a>
    <header class="surface content-card oc-profile-header atencion-heading">
        <div><p class="eyebrow">Ficha de atención</p><h1>Atención #<c:out value="${resumen.id()}"/></h1></div>
        <span class="status-badge atencion-payment" data-payment="${resumen.estadoPago()}">${resumen.estadoPago().name() eq 'PAGADA' ? 'Pagada' : 'Pendiente'}</span>
    </header>
    <c:if test="${not empty success}"><p class="alert alert-success mb-0" role="status"><c:out value="${success}"/></p></c:if>
    <section class="surface content-card" aria-labelledby="atencion-datos">
        <h2 id="atencion-datos">Resumen de la atención</h2>
        <dl class="atencion-tiles oc-detail-tiles">
            <div><dt>Paciente</dt><dd><c:out value="${resumen.paciente()}"/></dd></div>
            <div><dt>Odontólogo</dt><dd><c:out value="${resumen.odontologo()}"/></dd></div>
            <div><dt>Fecha y hora</dt><dd><layout:localDate value="${resumen.fechaHora().toLocalDate()}"/> <span class="atencion-time"><c:out value="${resumen.fechaHora().toLocalTime()}"/></span></dd></div>
            <div><dt>Total</dt><dd class="atencion-amount"><fmt:formatNumber value="${resumen.total()}" type="currency" currencyCode="PEN"/></dd></div>
        </dl>
    </section>
    <c:if test="${not empty clinica}">
        <section class="surface content-card" aria-labelledby="atencion-clinica">
            <h2 id="atencion-clinica">Información clínica</h2>
            <dl class="atencion-tiles oc-detail-tiles">
                <div><dt>Cita vinculada</dt><dd>#<c:out value="${clinica.cita().id()}"/></dd></div>
                <div><dt>Programación de la cita</dt><dd><layout:localDate value="${clinica.cita().fecha()}"/> · <c:out value="${clinica.cita().inicio()}"/>–<c:out value="${clinica.cita().fin()}"/></dd></div>
            </dl>
            <h3>Observaciones clínicas</h3>
            <p class="atencion-notes mb-0"><c:out value="${empty clinica.observaciones() ? 'Sin observaciones' : clinica.observaciones()}"/></p>
        </section>
        <section class="surface content-card" aria-labelledby="atencion-tratamientos">
            <h2 id="atencion-tratamientos">Tratamientos realizados</h2>
            <div class="oc-table-region" role="region" aria-labelledby="atencion-tratamientos" tabindex="0">
                <table class="table align-middle atencion-detail-table">
                    <thead><tr><th scope="col">Tratamiento</th><th scope="col">Cantidad</th><th scope="col">Precio unitario histórico</th><th scope="col">Subtotal</th></tr></thead>
                    <tbody><c:forEach var="linea" items="${clinica.detalles()}">
                        <tr><th scope="row"><c:out value="${linea.tratamiento()}"/></th><td><c:out value="${linea.cantidad()}"/></td>
                            <td class="atencion-nowrap"><fmt:formatNumber value="${linea.precioUnitario()}" type="currency" currencyCode="PEN"/></td><td class="atencion-nowrap"><fmt:formatNumber value="${linea.subtotal()}" type="currency" currencyCode="PEN"/></td></tr>
                    </c:forEach></tbody>
                </table>
            </div>
        </section>
    </c:if>
</layout:privateLayout>
