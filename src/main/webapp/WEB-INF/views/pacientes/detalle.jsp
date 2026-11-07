<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Ficha del paciente" section="pacientes">
    <a class="oc-action-link" href="<c:url value='/pacientes'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a pacientes</a>
    <section class="surface content-card patient-profile oc-profile-header" aria-labelledby="patient-profile-title">
        <div class="patient-heading">
            <div class="patient-person">
                <layout:patientAvatar firstName="${patient.nombres}" lastName="${patient.apellidos}"/>
                <div>
                    <p class="eyebrow">Ficha del paciente</p>
                    <h1 id="patient-profile-title"><c:out value='${patient.nombres}'/> <c:out value='${patient.apellidos}'/></h1>
                    <p class="patient-id mb-0"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#id-card'/>"/></svg> DNI <span class="patient-number"><c:out value='${patient.dni}'/></span></p>
                </div>
            </div>
            <c:if test="${canInvite}">
                <c:url var="invitacionUrl" value="/invitaciones-paciente"><c:param name="paciente" value="${patient.id}"/></c:url>
                <a class="btn btn-outline-secondary patient-action" href="<c:out value='${invitacionUrl}'/>">Invitación de cuenta</a>
            </c:if>
            <c:if test="${canWrite}">
                <c:url var="editarUrl" value="/pacientes"><c:param name="vista" value="editar"/><c:param name="id" value="${patient.id}"/></c:url>
                <a class="btn access-button patient-action" href="<c:out value='${editarUrl}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#edit'/>"/></svg> Editar paciente</a>
            </c:if>
        </div>
    </section>
    <c:if test="${not empty success}"><p class="alert alert-success mb-0" role="status"><c:out value='${success}'/></p></c:if>
    <section class="surface content-card" aria-labelledby="patient-info-title">
        <h2 id="patient-info-title">Información personal</h2>
        <dl class="patient-details oc-detail-tiles">
            <div><dt><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#phone'/>"/></svg> Teléfono</dt><dd><c:out value="${patient.telefono}" default="Sin registrar"/></dd></div>
            <div><dt><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg> Fecha de nacimiento</dt><dd><layout:localDate value="${patient.fechaNacimiento}" fallback="Sin registrar"/></dd></div>
            <div><dt><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#user'/>"/></svg> Estado</dt><dd><span class="status-badge patient-status" data-inactive="${not patient.activo}">${patient.activo ? 'Activo' : 'Inactivo'}</span></dd></div>
        </dl>
    </section>
</layout:privateLayout>
