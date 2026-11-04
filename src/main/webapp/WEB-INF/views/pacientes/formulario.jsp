<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<c:set var="formTitle" value="${empty patientId ? 'Registrar paciente' : 'Editar paciente'}"/>
<layout:privateLayout title="${formTitle}" section="pacientes">
    <a class="oc-action-link" href="<c:url value='/pacientes'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a pacientes</a>
    <section class="surface content-card patient-form" aria-labelledby="patient-form-title">
        <p class="eyebrow">Directorio del consultorio</p>
        <h1 id="patient-form-title"><c:out value="${formTitle}"/></h1>
        <p class="muted">Los campos marcados con <span class="patient-required">*</span> son obligatorios.</p>
        <c:if test="${not empty saveError}"><p class="alert alert-danger" role="alert"><c:out value='${saveError}'/></p></c:if>
        <c:if test="${not empty errors}"><p class="alert alert-danger" role="alert">Revisa los campos indicados antes de guardar.</p></c:if>
        <form action="<c:url value='/pacientes'/>" method="post">
            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
            <c:if test="${not empty patientId}"><input type="hidden" name="id" value="<c:out value='${patientId}'/>"></c:if>
            <fieldset class="patient-fieldset oc-form-section">
                <legend>Datos de identificación</legend>
                <div class="patient-field-grid">
                    <div>
                        <label for="dni" class="form-label">DNI <span class="patient-required" aria-hidden="true">*</span></label>
                        <input class="form-control" id="dni" name="dni" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" required value="<c:out value='${form.dni}'/>"
                               aria-invalid="${not empty errors.dni}" aria-describedby="dni-help dni-error">
                        <p class="patient-help" id="dni-help">8 dígitos, sin espacios.</p>
                        <p class="patient-field-error" id="dni-error"><c:out value='${errors.dni}'/></p>
                    </div>
                    <div>
                        <label for="nombres" class="form-label">Nombres <span class="patient-required" aria-hidden="true">*</span></label>
                        <input class="form-control" id="nombres" name="nombres" maxlength="80" required value="<c:out value='${form.nombres}'/>"
                               aria-invalid="${not empty errors.nombres}" aria-describedby="nombres-error">
                        <p class="patient-field-error" id="nombres-error"><c:out value='${errors.nombres}'/></p>
                    </div>
                    <div>
                        <label for="apellidos" class="form-label">Apellidos <span class="patient-required" aria-hidden="true">*</span></label>
                        <input class="form-control" id="apellidos" name="apellidos" maxlength="80" required value="<c:out value='${form.apellidos}'/>"
                               aria-invalid="${not empty errors.apellidos}" aria-describedby="apellidos-error">
                        <p class="patient-field-error" id="apellidos-error"><c:out value='${errors.apellidos}'/></p>
                    </div>
                </div>
            </fieldset>
            <fieldset class="patient-fieldset oc-form-section">
                <legend>Datos complementarios</legend>
                <div class="patient-field-grid">
                    <div>
                        <label for="telefono" class="form-label">Teléfono <span class="patient-optional">Opcional</span></label>
                        <input class="form-control" id="telefono" name="telefono" type="tel" maxlength="20" value="<c:out value='${form.telefono}'/>"
                               aria-invalid="${not empty errors.telefono}" aria-describedby="telefono-help telefono-error">
                        <p class="patient-help" id="telefono-help">Hasta 20 caracteres. Puedes incluir el prefijo internacional.</p>
                        <p class="patient-field-error" id="telefono-error"><c:out value='${errors.telefono}'/></p>
                    </div>
                    <div>
                        <label for="fechaNacimiento" class="form-label">Fecha de nacimiento <span class="patient-optional">Opcional</span></label>
                        <input class="form-control" id="fechaNacimiento" name="fechaNacimiento" type="date" value="<c:out value='${form.fechaNacimiento}'/>"
                               aria-invalid="${not empty errors.fechaNacimiento}" aria-describedby="fechaNacimiento-error">
                        <p class="patient-field-error" id="fechaNacimiento-error"><c:out value='${errors.fechaNacimiento}'/></p>
                    </div>
                </div>
            </fieldset>
            <div class="patient-form-actions">
                <a class="btn btn-outline-secondary" href="<c:url value='/pacientes'/>">Cancelar</a>
                <button class="btn access-button" type="submit">Guardar paciente</button>
            </div>
        </form>
    </section>
</layout:privateLayout>
