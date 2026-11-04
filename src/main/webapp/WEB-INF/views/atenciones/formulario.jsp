<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<fmt:setLocale value="es_PE"/>
<layout:privateLayout title="Registrar atención" section="atenciones">
    <a class="oc-action-link" href="<c:url value='/atenciones'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a Atenciones</a>
    <header class="surface content-card oc-profile-header">
        <p class="eyebrow">Registro clínico</p><h1>Registrar atención</h1>
        <p class="muted mb-0">Selecciona la cita y documenta los tratamientos realizados.</p>
    </header>
    <c:if test="${not empty error}"><div class="alert alert-danger mb-0" role="alert">
        <c:out value="${error}"/>
        <c:if test="${requiresRefresh}"><p class="mb-0">Revisa la programación actualizada y vuelve a seleccionar una cita antes de registrar.</p></c:if>
    </div></c:if>
    <form class="surface content-card atencion-form" method="post" action="<c:url value='/atenciones'/>" data-atencion-form>
        <input type="hidden" name="accion" value="registrar">
        <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="pagina" value="<c:out value='${pageNumber}'/>">
        <fieldset class="oc-form-section">
            <legend>Cita y observaciones</legend>
            <label class="form-label" for="cita">Cita elegible</label>
            <select class="form-select" id="cita" name="cita" required>
                <option value="">Selecciona una cita</option>
                <c:forEach var="cita" items="${citasElegibles}">
                    <c:set var="snapshot" value="${cita.id()}|${cita.fecha()}|${cita.inicio()}|${cita.fin()}"/>
                    <option value="<c:out value='${snapshot}'/>" ${snapshot eq selectedCita ? 'selected' : ''}><c:out value="${cita.paciente()}"/> · <c:out value="${cita.fecha()}"/> · <c:out value="${cita.inicio()}"/>–<c:out value="${cita.fin()}"/></option>
                </c:forEach>
            </select>
            <p id="atencion-cita-preview" class="muted mb-0" aria-live="polite" hidden></p>
            <c:if test="${empty citasElegibles}"><p class="muted">No hay citas elegibles en esta página.</p></c:if>
            <c:if test="${hasPrevious or hasNext}">
        <nav class="atencion-pagination" aria-label="Paginación">
            <span class="oc-page-label" aria-current="page">Página ${pageNumber}</span>
            <c:if test="${hasPrevious}">
                <c:url var="previous" value="/atenciones"><c:param name="pagina" value="${pageNumber - 1}"/><c:param name="vista" value="nuevo"/></c:url>
                <a class="btn btn-outline-secondary" href="<c:out value='${previous}'/>">Anterior</a>
            </c:if>
            <c:if test="${hasNext}">
                <c:url var="next" value="/atenciones"><c:param name="pagina" value="${pageNumber + 1}"/><c:param name="vista" value="nuevo"/></c:url>
                <a class="btn btn-outline-secondary" href="<c:out value='${next}'/>">Siguiente</a>
            </c:if>
        </nav>
    </c:if>
            <label class="form-label mt-3" for="observaciones">Observaciones clínicas <span class="muted">(opcional)</span></label>
            <textarea class="form-control" id="observaciones" name="observaciones" rows="4" maxlength="500" aria-describedby="atencion-nota-limite"><c:if test="${not empty registro}"><c:out value="${registro.observaciones()}"/></c:if></textarea>
            <p class="form-text mb-0" id="atencion-nota-limite">Hasta 500 caracteres.</p>
        </fieldset>
        <fieldset class="oc-form-section">
            <legend>Tratamientos realizados</legend>
            <div class="atencion-picker" data-picker hidden>
                <div><label class="form-label" for="atencion-tratamiento">Tratamiento activo</label>
                    <select class="form-select" id="atencion-tratamiento"><option value="">Selecciona un tratamiento</option>
                        <c:forEach var="t" items="${tratamientosActivos}"><option value="${t.id()}"><c:out value="${t.nombre()}"/> · <fmt:formatNumber value="${t.precio()}" type="currency" currencyCode="PEN"/></option></c:forEach>
                    </select></div>
                <div><label class="form-label" for="atencion-cantidad">Cantidad</label>
                    <input class="form-control" id="atencion-cantidad" type="number" min="1" max="2147483647" step="1" value="1"></div>
                <button class="btn btn-outline-secondary" type="button" data-add><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Añadir tratamiento</button>
            </div>
            <p class="muted" data-line-hint>Indica la cantidad de cada tratamiento realizado y deja las demás en blanco.</p>
            <p class="muted mb-0" data-empty hidden>Aún no has añadido tratamientos.</p>
            <p class="visually-hidden" aria-live="polite" data-announcement></p>
            <div class="atencion-lines">
                <c:forEach var="t" items="${tratamientosActivos}">
                    <c:set var="id" value="${t.id()}"/>
                    <div class="atencion-line" data-id="${id}" data-price="${t.precio()}">
                        <input type="hidden" name="tratamiento" value="${id}">
                        <div><label class="form-label" for="cantidad-${id}"><c:out value="${t.nombre()}"/></label>
                            <span class="muted atencion-unit">Precio unitario <fmt:formatNumber value="${t.precio()}" type="currency" currencyCode="PEN"/></span></div>
                        <div><label class="form-label" for="cantidad-${id}">Cantidad</label>
                            <input class="form-control" id="cantidad-${id}" type="number" name="cantidad" min="1" max="2147483647" step="1" value="<c:out value='${cantidades[id]}'/>"></div>
                        <div data-estimate hidden><span class="muted">Subtotal</span><output for="cantidad-${id}" data-subtotal></output></div>
                        <button class="btn btn-outline-secondary" type="button" data-remove aria-label="Quitar <c:out value='${t.nombre()}'/>" hidden>Quitar</button>
                    </div>
                </c:forEach>
            </div>
            <p class="atencion-total mb-0" data-total-container hidden>Total estimado <output data-total>—</output></p>
            <p class="form-text mb-0">El importe definitivo se calcula en el servidor con los precios vigentes.</p>
        </fieldset>
        <div class="atencion-form-actions">
            <p class="muted mb-0">Al confirmar, la cita pasará a <strong>ATENDIDA</strong>.</p>
            <a class="btn btn-outline-secondary" href="<c:url value='/atenciones'/>">Cancelar</a>
            <button class="btn access-button" type="submit" ${empty citasElegibles or empty tratamientosActivos ? 'disabled' : ''}>Registrar atención</button>
        </div>
    </form>
</layout:privateLayout>
