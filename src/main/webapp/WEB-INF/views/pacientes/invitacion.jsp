<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<c:url var="volver" value="/pacientes">
    <c:param name="vista" value="detalle"/><c:param name="id" value="${pacienteId}"/>
</c:url>
<c:url var="estadoUrl" value="/invitaciones-paciente"><c:param name="paciente" value="${pacienteId}"/></c:url>
<layout:privateLayout title="Invitación de cuenta" section="pacientes">
    <a class="oc-action-link" href="<c:out value='${volver}'/>"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a la ficha</a>
    <header class="surface content-card oc-profile-header">
        <p class="eyebrow">Acceso del paciente</p>
        <h1>Invitación de cuenta</h1>
        <p class="muted mb-0">Emite y entrega el código en el consultorio tras verificar la identidad del paciente.</p>
    </header>
    <c:choose>
        <c:when test="${not empty codigoEmitido}">
            <section class="surface content-card" aria-labelledby="codigo-titulo">
                <h2 id="codigo-titulo">Código emitido</h2>
                <p>Entrégalo presencialmente. Solo se muestra aquí y vence en 24 horas.</p>
                <p class="mb-3"><code class="user-select-all text-break"><c:out value="${codigoEmitido}"/></code></p>
                <a class="btn access-button" href="<c:out value='${estadoUrl}'/>">Consultar estado</a>
            </section>
        </c:when>
        <c:otherwise>
            <section class="surface content-card" aria-labelledby="ficha-titulo">
                <h2 id="ficha-titulo"><c:out value="${ficha.nombre()}"/></h2>
                <p class="muted">Ficha #<c:out value="${ficha.id()}"/> · ${ficha.activa() ? 'Activa' : 'Inactiva'} · ${ficha.vinculada() ? 'Con cuenta' : 'Sin cuenta'}</p>
                <p>Última invitación <strong><c:out value="${ficha.estado()}"/></strong></p>
                <c:if test="${not empty error}"><p class="alert alert-danger" role="alert"><c:out value="${error}"/></p></c:if>
                <div class="d-flex flex-wrap align-items-end gap-3">
                    <c:if test="${ficha.activa() and not ficha.vinculada()}">
                        <form method="post" action="<c:url value='/invitaciones-paciente'/>">
                            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="paciente" value="${pacienteId}">
                            <input type="hidden" name="accion" value="emitir">
                            <div class="form-check mb-3">
                                <input class="form-check-input" type="checkbox" id="identidad" name="identidadVerificada" value="si" required>
                                <label class="form-check-label" for="identidad">Verifiqué presencialmente la identidad del paciente.</label>
                            </div>
                            <button class="btn access-button" type="submit">${ficha.estado() eq 'Vigente' ? 'Emitir nuevo código' : 'Emitir código'}</button>
                            <c:if test="${ficha.estado() eq 'Vigente'}"><p class="form-text mb-0">El código anterior quedará revocado.</p></c:if>
                        </form>
                    </c:if>
                    <c:if test="${ficha.estado() eq 'Vigente'}">
                        <form method="post" action="<c:url value='/invitaciones-paciente'/>">
                            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="paciente" value="${pacienteId}">
                            <input type="hidden" name="invitacion" value="${ficha.invitacionId()}">
                            <input type="hidden" name="accion" value="revocar">
                            <button class="btn btn-outline-secondary" type="submit">Revocar invitación</button>
                        </form>
                    </c:if>
                </div>
            </section>
        </c:otherwise>
    </c:choose>
</layout:privateLayout>
