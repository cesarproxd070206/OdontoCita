<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Datos del tratamiento" section="tratamientos">
    <a class="oc-action-link" href="<c:url value='/tratamientos'/>"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver al catálogo</a>
    <header class="surface content-card oc-profile-header">
        <p class="eyebrow">Catálogo clínico</p>
        <h1>${empty id ? 'Registrar tratamiento' : 'Editar tratamiento'}</h1>
        <p class="muted mb-0">Completa los datos que se usarán en el catálogo del consultorio.</p>
    </header>
    <form class="surface content-card tr-form" method="post" action="<c:url value='/tratamientos'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="accion" value="${empty id ? 'registrar' : 'editar'}">
        <c:if test="${not empty id}"><input type="hidden" name="id" value="${id}"></c:if>
        <fieldset class="oc-form-section">
            <legend>Datos del tratamiento</legend>
            <p class="form-text">Los campos marcados con * son obligatorios.</p>
            <div class="tr-form-grid">
                <div class="tr-form-wide">
                    <label class="form-label" for="nombre">Nombre *</label>
                    <input class="form-control ${empty errorNombre ? '' : 'is-invalid'}" id="nombre" name="nombre" required maxlength="100"
                           aria-invalid="${not empty errorNombre}" aria-describedby="nombre-ayuda nombre-error" value="<c:out value='${datos.nombre()}'/>">
                    <div class="invalid-feedback" id="nombre-error"><c:out value="${errorNombre}"/></div>
                    <p class="form-text" id="nombre-ayuda">${empty id ? 'Hasta 100 caracteres.' : 'El nombre se conserva cuando existe historial clínico.'}</p>
                </div>
                <div class="tr-form-wide">
                    <label class="form-label" for="descripcion">Descripción <span class="muted">(opcional)</span></label>
                    <textarea class="form-control ${empty errorDescripcion ? '' : 'is-invalid'}" id="descripcion" name="descripcion" rows="4" maxlength="250"
                              aria-invalid="${not empty errorDescripcion}" aria-describedby="descripcion-error"><c:out value="${datos.descripcion()}"/></textarea>
                    <div class="invalid-feedback" id="descripcion-error"><c:out value="${errorDescripcion}"/></div>
                </div>
                <div>
                    <label class="form-label" for="precio">Precio *</label>
                    <div class="input-group has-validation">
                        <span class="input-group-text" aria-hidden="true">S/</span>
                        <input class="form-control ${empty errorPrecio ? '' : 'is-invalid'}" id="precio" name="precio" required inputmode="decimal" maxlength="11"
                               aria-invalid="${not empty errorPrecio}" aria-describedby="precio-ayuda precio-error" value="<c:out value='${datos.precio()}'/>">
                        <div class="invalid-feedback" id="precio-error"><c:out value="${errorPrecio}"/></div>
                    </div>
                    <p class="form-text" id="precio-ayuda">Importe en soles, con hasta dos decimales. Se aplica a futuras atenciones.</p>
                </div>
                <div>
                    <p class="form-label mb-2">Estado ${empty id ? 'inicial' : 'actual'}</p>
                    <span class="tr-status ${tratamientoActivo ? 'tr-status-active' : ''}">${tratamientoActivo ? 'Activo' : 'Inactivo'}</span>
                    <p class="form-text">Puedes cambiar el estado desde el catálogo.</p>
                </div>
            </div>
        </fieldset>
        <div class="tr-actions tr-form-actions">
            <a class="btn btn-outline-secondary" href="<c:url value='/tratamientos'/>">Cancelar</a>
            <button class="btn access-button" type="submit">${empty id ? 'Guardar tratamiento' : 'Guardar cambios'}</button>
        </div>
    </form>
</layout:privateLayout>
