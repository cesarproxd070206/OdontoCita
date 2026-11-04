<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Formulario de horario" section="horarios">
    <c:url var="back" value="/horarios"><c:param name="odontologo" value="${selected ne null ? selected : profesional.id()}"/></c:url>
    <a class="oc-action-link" href="<c:out value='${back}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a Horarios</a>
    <header class="surface content-card oc-profile-header">
        <p class="eyebrow">Semana laboral</p><h1>${empty bloque ? 'Nuevo horario' : 'Editar horario'}</h1>
        <p class="muted mb-0">Configura un bloque de trabajo dentro del mismo día.</p>
    </header>
    <%@ include file="conflicto.jspf" %>
    <form class="surface content-card hr-form" method="post" action="<c:url value='/horarios'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="accion" value="${empty bloque ? 'registrar' : 'editar'}">
        <c:if test="${not empty bloque}"><input type="hidden" name="id" value="${bloque.id()}"></c:if>
        <fieldset class="oc-form-section">
            <legend>Datos del bloque</legend>
            <c:choose><c:when test="${empty bloque}">
                <label class="form-label" for="odontologo">Odontólogo activo</label>
                <select class="form-select" id="odontologo" name="odontologo" required>
                    <option value="">Selecciona un profesional</option>
                    <c:forEach var="p" items="${profesionales}"><option value="${p.id()}" ${p.id() eq selected ? 'selected' : ''}><c:out value="${p.nombre()}"/></option></c:forEach>
                </select>
                <c:if test="${empty profesionales}"><p class="form-text">No hay odontólogos activos disponibles.</p></c:if>
            </c:when><c:otherwise>
                <p><strong>Odontólogo</strong> · <c:out value="${profesional.nombre()}"/></p>
                <p class="form-text">La edición puede afectar citas programadas. Se comprobará que conserven su cobertura.</p>
            </c:otherwise></c:choose>
            <div class="hr-fields">
                <div><label class="form-label" for="dia">Día de la semana</label><select class="form-select" id="dia" name="dia" required>
                    <option value="">Selecciona un día</option>
                    <c:forEach var="d" begin="1" end="7"><option value="${d}" ${not empty franja and franja.dia() eq d ? 'selected' : ''}><c:out value="${dias[d]}"/></option></c:forEach>
                </select></div>
                <div><label class="form-label" for="inicio">Hora de inicio</label><input class="form-control" id="inicio" type="time" name="inicio" step="1" required value="<c:out value='${empty franja ? "" : franja.inicio()}'/>"></div>
                <div><label class="form-label" for="fin">Hora de fin</label><input class="form-control" id="fin" type="time" name="fin" step="1" required value="<c:out value='${empty franja ? "" : franja.fin()}'/>"></div>
            </div>
            <p class="form-text mb-0">La hora de inicio debe ser anterior a la de fin.</p>
        </fieldset>
        <div class="hr-actions hr-form-actions"><a class="btn btn-outline-secondary" href="<c:out value='${back}'/>">Cancelar</a>
            <button class="btn access-button" type="submit" ${empty bloque and empty profesionales ? 'disabled' : ''}>${empty bloque ? 'Registrar horario' : 'Guardar cambios'}</button></div>
    </form>
</layout:privateLayout>
