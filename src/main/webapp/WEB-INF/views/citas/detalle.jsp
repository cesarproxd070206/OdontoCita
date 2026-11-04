<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Ficha de cita" section="citas">
    <a class="oc-action-link" href="<c:url value='/citas'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a la agenda</a>
    <section class="surface content-card cita-profile oc-profile-header" aria-labelledby="cita-detail-title">
        <div class="cita-heading">
            <div><p class="eyebrow">Ficha de agenda</p><h1 id="cita-detail-title">Cita #<c:out value='${appointment.id}'/></h1><p class="cita-profile-time mb-0"><layout:localDate value="${appointment.fecha}"/> · <c:out value="${appointment.horaInicio}"/>–<c:out value="${appointment.horaFin}"/></p></div>
            <span class="status-badge" data-status="<c:out value='${appointment.estado}'/>">${appointment.estado.toString() eq 'NO_ASISTIO' ? 'NO ASISTIÓ' : appointment.estado}</span>
        </div>
    </section>
    <c:if test="${not empty success}"><p class="alert alert-success mb-0" role="status"><c:out value='${success}'/></p></c:if>
    <section class="surface content-card" aria-labelledby="cita-information-title">
        <h2 id="cita-information-title">Datos de la cita</h2>
        <dl class="cita-grid cita-details oc-detail-tiles">
            <div><dt>Paciente</dt><dd><span class="cita-person"><layout:patientAvatar firstName="${appointment.paciente.nombres}" lastName="${appointment.paciente.apellidos}"/>
    <span><c:out value='${appointment.paciente.nombres}'/> <c:out value='${appointment.paciente.apellidos}'/></span></span></dd></div>
            <div><dt>Odontólogo</dt><dd><span class="cita-person"><layout:patientAvatar firstName="${appointment.odontologo.nombres}" lastName="${appointment.odontologo.apellidos}"/>
    <span><c:out value='${appointment.odontologo.nombres}'/> <c:out value='${appointment.odontologo.apellidos}'/></span></span></dd></div>
            <div><dt><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#user'/>"/></svg> Registrada por</dt><dd><c:out value='${appointment.creadoPor.username}'/></dd></div>
            <div class="cita-reason"><dt>Motivo de consulta</dt><dd><c:out value="${appointment.motivo}" default="Sin registrar"/></dd></div>
        </dl>
        <c:if test="${canWrite and appointment.estado.toString() eq 'PROGRAMADA'}">
            <c:url var="edit" value="/citas"><c:param name="vista" value="reprogramar"/><c:param name="id" value="${appointment.id}"/></c:url>
            <div class="cita-detail-actions">
                <a class="btn access-button cita-link" href="<c:out value='${edit}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#edit'/>"/></svg> Reprogramar</a>
                <details class="cita-cancel">
                    <summary>Cancelar cita</summary>
                    <p class="muted mt-2">Confirma que deseas cancelar esta cita. Su ficha quedará en el historial.</p>
                    <form method="post" action="<c:url value='/citas'/>">
                        <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="accion" value="cancelar">
                        <input type="hidden" name="id" value="<c:out value='${appointment.id}'/>">
                        <button class="btn btn-outline-danger" type="submit">Confirmar cancelación</button>
                    </form>
                </details>
            </div>
        </c:if>
    </section>
</layout:privateLayout>
