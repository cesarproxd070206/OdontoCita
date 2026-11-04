<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Horarios" section="horarios">
    <header class="surface content-card oc-profile-header hr-heading">
        <div><p class="eyebrow">Organización clínica</p><h1>Horarios</h1><p class="muted mb-0">Consulta los bloques laborales por profesional.</p></div>
        <c:if test="${canWrite}">
            <c:url var="nuevo" value="/horarios"><c:param name="vista" value="nuevo"/><c:param name="odontologo" value="${profesional.id()}"/></c:url>
            <a class="btn access-button" href="<c:out value='${nuevo}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Nuevo horario</a>
        </c:if>
    </header>
    <section class="surface content-card" aria-labelledby="hr-week-title">
        <h2 id="hr-week-title">Semana laboral</h2>
        <c:if test="${showSelector and not empty profesionales}">
            <form class="oc-module-toolbar hr-selector" method="get" action="<c:url value='/horarios'/>">
                <div><label class="form-label" for="odontologo">Odontólogo</label>
                    <select class="form-select" id="odontologo" name="odontologo">
                        <c:forEach var="p" items="${profesionales}"><option value="${p.id()}" ${p.id() eq profesional.id() ? 'selected' : ''}><c:out value="${p.nombre()}"/></option></c:forEach>
                    </select></div>
                <button class="btn btn-outline-secondary" type="submit">Consultar semana</button>
            </form>
        </c:if>
        <c:choose><c:when test="${empty profesional}"><p class="hr-empty">No hay un profesional asociado para consultar.</p></c:when>
        <c:otherwise>
            <p class="hr-professional"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#user'/>"/></svg> <strong><c:out value="${profesional.nombre()}"/></strong></p>
            <p class="muted">Las franjas representan la jornada laboral. La disponibilidad de citas se consulta en la agenda.</p>
            <c:if test="${sinBloques}"><p class="hr-empty">Este profesional aún no tiene bloques registrados.</p></c:if>
            <div class="hr-week">
                <c:forEach var="d" items="${semana}">
                    <section class="hr-day" aria-labelledby="hr-day-${d.numero()}">
                        <h3 id="hr-day-${d.numero()}"><c:out value="${dias[d.numero()]}"/></h3>
                        <c:if test="${empty d.bloques()}"><p class="muted mb-0">Sin bloques</p></c:if>
                        <c:forEach var="b" items="${d.bloques()}">
                            <c:url var="detalle" value="/horarios"><c:param name="vista" value="detalle"/><c:param name="id" value="${b.id()}"/></c:url>
                            <div class="hr-block">
                                <a class="oc-action-link" href="<c:out value='${detalle}'/>"><c:out value="${b.inicio()}"/>–<c:out value="${b.fin()}"/></a>
                                <span class="status-badge hr-status" data-active="${b.activo()}">${b.activo() ? 'Activo' : 'Inactivo'}</span>
                                <c:if test="${canWrite}"><c:url var="editar" value="/horarios"><c:param name="vista" value="editar"/><c:param name="id" value="${b.id()}"/></c:url>
                                    <a class="oc-action-link" href="<c:out value='${editar}'/>" aria-label="Editar bloque ${b.id()}">Editar</a></c:if>
                            </div>
                        </c:forEach>
                    </section>
                </c:forEach>
            </div>
        </c:otherwise></c:choose>
    </section>
</layout:privateLayout>
