<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Detalle de horario" section="horarios">
    <c:url var="back" value="/horarios"><c:param name="odontologo" value="${selected ne null ? selected : profesional.id()}"/></c:url>
    <a class="oc-action-link" href="<c:out value='${back}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a Horarios</a>
    <header class="surface content-card oc-profile-header hr-heading">
        <div><p class="eyebrow">Semana laboral</p><h1>Bloque #<c:out value="${bloque.id()}"/></h1><p class="muted mb-0"><c:out value="${profesional.nombre()}"/></p></div>
        <span class="status-badge hr-status" data-active="${bloque.activo()}">${bloque.activo() ? 'Activo' : 'Inactivo'}</span>
    </header>
    <c:if test="${not empty success}"><p class="alert alert-success mb-0" role="status"><c:out value="${success}"/></p></c:if>
    <%@ include file="conflicto.jspf" %>
    <section class="surface content-card" aria-labelledby="hr-block-title">
        <h2 id="hr-block-title">Franja laboral</h2>
        <dl class="hr-facts oc-detail-tiles">
            <div><dt>Día</dt><dd><c:out value="${dias[bloque.dia()]}"/></dd></div>
            <div><dt>Hora de inicio</dt><dd><c:out value="${bloque.inicio()}"/></dd></div>
            <div><dt>Hora de fin</dt><dd><c:out value="${bloque.fin()}"/></dd></div>
        </dl>
        <c:if test="${canWrite}">
            <div class="hr-actions">
                <c:url var="edit" value="/horarios"><c:param name="vista" value="editar"/><c:param name="id" value="${bloque.id()}"/></c:url>
                <a class="btn access-button" href="<c:out value='${edit}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#edit'/>"/></svg> Editar horario</a>
                <details class="hr-confirm">
                    <summary class="btn btn-outline-secondary">${bloque.activo() ? 'Desactivar bloque' : 'Activar bloque'}</summary>
                    <p class="muted mt-3">Confirma el cambio de estado. El sistema comprobará la cobertura de las citas y los solapamientos.</p>
                    <form method="post" action="<c:url value='/horarios'/>">
                        <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="accion" value="estado">
                        <input type="hidden" name="id" value="${bloque.id()}">
                        <input type="hidden" name="activo" value="${not bloque.activo()}">
                        <button type="submit" class="btn ${bloque.activo() ? 'btn-outline-danger' : 'access-button'}">${bloque.activo() ? 'Confirmar desactivación' : 'Confirmar activación'}</button>
                    </form>
                </details>
            </div>
        </c:if>
    </section>
</layout:privateLayout>
