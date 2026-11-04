<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Ficha profesional" section="odontologos">
    <c:set var="p" value="${ficha.profesional()}"/>
    <c:if test="${canList}"><a class="oc-action-link" href="<c:url value='/odontologos'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver al directorio</a></c:if>
    <header class="surface content-card oc-profile-header od-heading">
        <div class="od-person"><layout:patientAvatar firstName="${p.nombres()}" lastName="${p.apellidos()}"/>
            <div><p class="eyebrow">Ficha profesional</p><h1><c:out value="${p.nombres()}"/> <c:out value="${p.apellidos()}"/></h1>
                <p class="muted mb-0"><c:out value="${p.especialidad()}"/></p></div></div>
        <span class="status-badge od-status" data-active="${p.activo()}">${p.activo() ? 'Activo' : 'Inactivo'}</span>
    </header>
    <c:if test="${not empty success}"><p class="alert alert-success mb-0" role="status"><c:out value="${success}"/></p></c:if>
    <c:if test="${not empty error}"><p class="alert alert-danger mb-0" role="alert"><c:out value="${error}"/></p></c:if>
    <section class="surface content-card" aria-labelledby="od-profile-title">
        <h2 id="od-profile-title">Datos profesionales</h2>
        <dl class="od-tiles oc-detail-tiles">
            <div><dt>COP</dt><dd><c:out value="${p.cop()}"/></dd></div>
            <div><dt>Especialidad</dt><dd><c:out value="${p.especialidad()}"/></dd></div>
        </dl>
        <c:if test="${canWrite}"><div class="od-actions">
            <c:url var="edit" value="/odontologos"><c:param name="vista" value="editar"/><c:param name="id" value="${p.id()}"/></c:url>
            <a class="btn access-button" href="<c:out value='${edit}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#edit'/>"/></svg> Editar perfil</a>
            <details class="od-confirm">
                <summary class="btn btn-outline-secondary">${p.activo() ? 'Desactivar odontólogo' : 'Activar odontólogo'}</summary>
                <p class="muted">${p.activo() ? 'El profesional dejará de estar disponible para nuevas citas. Su historial y su cuenta se conservan.' : 'El profesional volverá a estar disponible para la agenda según sus horarios activos.'}</p>
                <form method="post" action="<c:url value='/odontologos'/>">
                    <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="accion" value="estado">
                    <input type="hidden" name="id" value="${p.id()}">
                    <input type="hidden" name="activo" value="${not p.activo()}">
                    <button class="btn ${p.activo() ? 'btn-outline-danger' : 'access-button'}" type="submit">${p.activo() ? 'Confirmar desactivación' : 'Confirmar activación'}</button>
                </form>
            </details>
        </div></c:if>
    </section>
    <section class="surface content-card" aria-labelledby="od-schedule-title">
        <h2 id="od-schedule-title">Horarios asociados</h2>
        <c:url var="agendaLaboral" value="/horarios"><c:param name="odontologo" value="${p.id()}"/></c:url>
        <a class="oc-action-link" href="<c:out value='${agendaLaboral}'/>">Ver semana laboral</a>
        <c:choose><c:when test="${empty ficha.horarios()}"><p class="muted mb-0">Este profesional aún no tiene bloques registrados.</p></c:when>
        <c:otherwise><div class="od-schedule"><c:forEach var="h" items="${ficha.horarios()}">
            <div class="od-block"><strong><c:out value="${dias[h.dia()]}"/></strong><span><c:out value="${h.inicio()}"/>–<c:out value="${h.fin()}"/></span><span class="status-badge od-status" data-active="${h.activo()}">${h.activo() ? 'Activo' : 'Inactivo'}</span></div>
        </c:forEach></div></c:otherwise></c:choose>
    </section>
</layout:privateLayout>
