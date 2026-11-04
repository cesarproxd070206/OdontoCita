<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Datos de odontólogo" section="odontologos">
    <a class="oc-action-link" href="<c:url value='/odontologos'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver al directorio</a>
    <header class="surface content-card oc-profile-header">
        <p class="eyebrow">Equipo clínico</p><h1>${empty actual ? 'Registrar odontólogo' : 'Editar odontólogo'}</h1>
        <p class="muted mb-0">Completa los datos profesionales según el registro del consultorio.</p>
    </header>
    <c:if test="${not empty error}"><p class="alert alert-danger mb-0" role="alert"><c:out value="${error}"/></p></c:if>
    <form class="surface content-card od-form" method="post" action="<c:url value='/odontologos'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="accion" value="${empty actual ? 'registrar' : 'editar'}">
        <c:if test="${not empty actual}"><input type="hidden" name="id" value="${actual.id()}"/></c:if>
        <fieldset class="oc-form-section"><legend>Datos profesionales</legend>
            <p class="form-text">Todos los campos son obligatorios.</p>
            <div class="od-form-grid">
                <div><label class="form-label" for="nombres">Nombres</label><input class="form-control" id="nombres" name="nombres" maxlength="80" required value="<c:out value='${empty datos ? "" : datos.nombres()}'/>"></div>
                <div><label class="form-label" for="apellidos">Apellidos</label><input class="form-control" id="apellidos" name="apellidos" maxlength="80" required value="<c:out value='${empty datos ? "" : datos.apellidos()}'/>"></div>
                <div><label class="form-label" for="cop">COP</label><input class="form-control" id="cop" name="cop" maxlength="20" required value="<c:out value='${empty datos ? "" : datos.cop()}'/>"></div>
                <div><label class="form-label" for="especialidad">Especialidad</label>
                    <select class="form-select" id="especialidad" name="especialidad" required>
                        <option value="">Selecciona una especialidad</option>
                        <c:set var="actualDisponible" value="${false}"/>
                        <c:forEach var="e" items="${especialidades}">
                            <c:if test="${not empty actual and e.id() eq actual.especialidadId()}"><c:set var="actualDisponible" value="${true}"/></c:if>
                            <option value="${e.id()}" ${not empty datos and datos.especialidadId() eq e.id() ? 'selected' : ''}><c:out value="${e.nombre()}"/></option>
                        </c:forEach>
                        <c:if test="${not empty actual and not actualDisponible}"><option value="${actual.especialidadId()}" ${datos.especialidadId() eq actual.especialidadId() ? 'selected' : ''}><c:out value="${actual.especialidad()}"/> (actual, inactiva)</option></c:if>
                    </select>
                </div>
            </div>
        </fieldset>
        <c:if test="${empty actual}"><fieldset class="oc-form-section"><legend>Vinculación de cuenta</legend>
            <label class="form-label" for="usuario">Cuenta de odontólogo existente</label><select class="form-select" id="usuario" name="usuario" required>
                <option value="">Selecciona una cuenta elegible</option>
                <c:forEach var="cuenta" items="${cuentas}"><option value="${cuenta.id()}" ${selectedCuenta eq cuenta.id() ? 'selected' : ''}><c:out value="${cuenta.nombre()}"/></option></c:forEach>
            </select>
            <c:if test="${empty cuentas}"><p class="form-text mb-0">No hay cuentas activas de odontólogo disponibles para vincular.</p></c:if>
        </fieldset></c:if>
        <div class="od-actions od-form-actions"><a class="btn btn-outline-secondary" href="<c:url value='/odontologos'/>">Cancelar</a>
            <button class="btn access-button" type="submit" ${empty actual and (empty cuentas or empty especialidades) ? 'disabled' : ''}>${empty actual ? 'Registrar odontólogo' : 'Guardar cambios'}</button></div>
    </form>
</layout:privateLayout>
