<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<fmt:setLocale value="es_PE"/>
<layout:privateLayout title="Atenciones" section="atenciones">
    <header class="surface content-card oc-profile-header atencion-heading">
        <div><p class="eyebrow">Registro clínico</p><h1>Atenciones odontológicas</h1>
            <p class="muted mb-0">Consulta las atenciones registradas y su estado de pago.</p></div>
        <c:if test="${canRegister}"><a class="btn access-button" href="<c:url value='/atenciones?vista=nuevo'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Registrar atención</a></c:if>
    </header>
    <section class="surface content-card" aria-labelledby="atenciones-lista">
        <h2 id="atenciones-lista">Historial de atenciones</h2>
        <c:choose>
            <c:when test="${empty atenciones}">
                <div class="atencion-empty"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg><h3>No hay atenciones en esta página</h3>
                    <p class="muted mb-0">Las atenciones registradas aparecerán aquí.</p></div>
            </c:when>
            <c:otherwise>
                <p class="oc-table-hint" id="atencion-scroll">Desplaza la tabla para ver todas las columnas.</p>
                <div class="oc-table-region" role="region" aria-labelledby="atenciones-lista" aria-describedby="atencion-scroll" tabindex="0">
                    <table class="table table-hover align-middle atencion-list">
                        <thead><tr><th scope="col">Atención</th><th scope="col">Paciente</th><th scope="col">Odontólogo</th><th scope="col">Fecha y hora</th><th scope="col">Total</th><th scope="col">Pago</th><th scope="col">Acción</th></tr></thead>
                        <tbody><c:forEach var="a" items="${atenciones}">
                            <c:url var="detail" value="/atenciones"><c:param name="vista" value="detalle"/><c:param name="id" value="${a.id()}"/></c:url>
                            <tr><th scope="row">#<c:out value="${a.id()}"/></th><td class="atencion-person"><strong><c:out value="${a.paciente()}"/></strong></td>
                                <td class="atencion-person"><c:out value="${a.odontologo()}"/></td><td class="atencion-nowrap"><layout:localDate value="${a.fechaHora().toLocalDate()}"/> <span class="atencion-time"><c:out value="${a.fechaHora().toLocalTime()}"/></span></td>
                                <td class="atencion-nowrap"><fmt:formatNumber value="${a.total()}" type="currency" currencyCode="PEN"/></td><td><span class="status-badge atencion-payment" data-payment="${a.estadoPago()}">${a.estadoPago().name() eq 'PAGADA' ? 'Pagada' : 'Pendiente'}</span></td>
                                <td><a class="oc-action-link oc-record-action atencion-nowrap" href="<c:out value='${detail}'/>" aria-label="Ver ficha de atención ${a.id()}">Ver ficha <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a></td></tr>
                        </c:forEach></tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
        <c:if test="${hasPrevious or hasNext}">
        <nav class="atencion-pagination" aria-label="Paginación">
            <span class="oc-page-label" aria-current="page">Página ${pageNumber}</span>
            <c:if test="${hasPrevious}">
                <c:url var="previous" value="/atenciones"><c:param name="pagina" value="${pageNumber - 1}"/></c:url>
                <a class="btn btn-outline-secondary" href="<c:out value='${previous}'/>">Anterior</a>
            </c:if>
            <c:if test="${hasNext}">
                <c:url var="next" value="/atenciones"><c:param name="pagina" value="${pageNumber + 1}"/></c:url>
                <a class="btn btn-outline-secondary" href="<c:out value='${next}'/>">Siguiente</a>
            </c:if>
        </nav>
    </c:if>
    </section>
</layout:privateLayout>
