<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Formulario de cita" section="citas">
    <a class="oc-action-link" href="<c:url value='/citas'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a la agenda</a>
    <section class="surface content-card cita-form" aria-labelledby="cita-form-title">
        <p class="eyebrow">Agenda del consultorio</p>
        <h1 id="cita-form-title">${empty appointment ? 'Registrar cita' : 'Reprogramar cita'}</h1>
        <p class="muted">Los campos con <span class="cita-required">*</span> son obligatorios.</p>
        <a class="oc-action-link" href="<c:url value='/citas?vista=disponibilidad'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#clock'/>"/></svg> Consultar disponibilidad</a>
        <form method="post" action="<c:url value='/citas'/>" aria-describedby="${not empty error ? 'cita-form-error' : ''}">
            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="accion" value="${empty appointment ? 'registrar' : 'reprogramar'}">
            <fieldset class="cita-fieldset oc-form-section">
                <legend>Paciente y profesional</legend>
                <div class="cita-grid">
                    <c:choose>
                        <c:when test="${empty appointment}">
                            <layout:citaSelect field="paciente" label="Paciente" options="${choices.patients}" selected="${selectedPatient}" mandatory="true"/>
                            <layout:citaSelect field="odontologo" label="Odontólogo" options="${choices.dentists}" selected="${selectedDentist}" mandatory="true"/>
                        </c:when>
                        <c:otherwise>
                            <input type="hidden" name="id" value="<c:out value='${appointment.id}'/>">
                            <div><strong>Paciente</strong><p class="mb-0"><c:out value='${appointment.paciente.nombres}'/> <c:out value='${appointment.paciente.apellidos}'/></p></div>
                            <div><strong>Odontólogo</strong><p class="mb-0"><c:out value='${appointment.odontologo.nombres}'/> <c:out value='${appointment.odontologo.apellidos}'/></p></div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </fieldset>
            <fieldset class="cita-fieldset oc-form-section">
                <legend>Fecha y horario</legend>
                <div class="cita-grid">
                    <div>
                        <label class="form-label" for="fecha">Fecha <span class="cita-required" aria-hidden="true">*</span></label>
                        <input class="form-control" type="date" id="fecha" name="fecha" value="<c:out value='${selectedDate}'/>" required>
                    </div>
                    <div><label class="form-label" for="inicio">Hora inicial <span class="cita-required" aria-hidden="true">*</span></label>
                        <input class="form-control" type="time" step="1" id="inicio" name="inicio" value="<c:out value='${start}'/>" required></div>
                    <div><label class="form-label" for="fin">Hora final <span class="cita-required" aria-hidden="true">*</span></label>
                        <input class="form-control" type="time" step="1" id="fin" name="fin" value="<c:out value='${end}'/>" required></div>
                </div>
            </fieldset>
            <c:if test="${not empty error}">
                <p class="alert alert-danger mt-3 mb-0" id="cita-form-error" role="alert"><c:out value='${error}'/></p>
            </c:if>
            <c:if test="${empty appointment}">
                <fieldset class="cita-fieldset oc-form-section">
                    <legend>Motivo de consulta</legend>
                    <label class="form-label" for="motivo">Motivo (opcional)</label>
                    <textarea class="form-control" id="motivo" name="motivo" maxlength="200" rows="3" aria-describedby="cita-reason-help"><c:out value='${reason}'/></textarea>
                    <p class="muted small mb-0" id="cita-reason-help">Hasta 200 caracteres.</p>
                </fieldset>
            </c:if>
            <div class="cita-actions cita-form-actions">
                <a class="btn btn-outline-secondary" href="<c:url value='/citas'/>">Volver a la agenda</a>
                <button class="btn access-button" type="submit">Guardar cita</button>
            </div>
        </form>
    </section>
</layout:privateLayout>
