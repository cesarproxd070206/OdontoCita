<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Odontólogos" section="odontologos">
    <header class="surface content-card oc-profile-header od-heading">
        <div><p class="eyebrow">Equipo clínico</p><h1>Odontólogos</h1><p class="muted mb-0">Consulta el directorio profesional, sus especialidades y horarios.</p></div>
        <c:if test="${canWrite}"><a class="btn access-button" href="<c:url value='/odontologos?vista=nuevo'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Registrar odontólogo</a></c:if>
    </header>
    <section class="surface content-card" aria-labelledby="od-list-title">
        <h2 id="od-list-title">Directorio profesional</h2>
        <form class="oc-module-toolbar od-filters" method="get" action="<c:url value='/odontologos'/>">
            <div><label class="form-label" for="q">Buscar profesional</label><input class="form-control" type="search" name="q" id="q" value="<c:out value='${q}'/>" placeholder="Nombre, apellidos o COP"></div>
            <div><label class="form-label" for="especialidad">Especialidad</label><select class="form-select" id="especialidad" name="especialidad">
                <option value="">Todas</option>
                <c:forEach var="e" items="${especialidades}"><option value="${e.id()}" ${selectedEspecialidad eq e.id() ? 'selected' : ''}><c:out value="${e.nombre()}"/></option></c:forEach>
            </select></div>
            <div><label class="form-label" for="activo">Estado</label><select class="form-select" id="activo" name="activo">
                <option value="">Todos</option><option value="true" ${selectedEstado eq 'true' ? 'selected' : ''}>Activo</option><option value="false" ${selectedEstado eq 'false' ? 'selected' : ''}>Inactivo</option>
            </select></div>
            <div class="od-actions"><button class="btn access-button" type="submit"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#search'/>"/></svg> Buscar</button><a class="oc-action-link" href="<c:url value='/odontologos'/>">Limpiar filtros</a></div>
        </form>
        <c:choose><c:when test="${empty page.registros()}">
            <div class="od-empty"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#id-card'/>"/></svg><h3>No se encontraron odontólogos</h3><p class="muted mb-0">Prueba con otros filtros o vuelve al directorio completo.</p></div>
        </c:when><c:otherwise>
            <p class="oc-table-hint" id="od-scroll">Desplaza la tabla para ver todas las columnas.</p>
            <div class="oc-table-region" role="region" aria-labelledby="od-list-title" aria-describedby="od-scroll" tabindex="0">
                <table class="table table-hover align-middle od-table">
                    <thead><tr><th scope="col">Profesional</th><th scope="col">COP</th><th scope="col">Especialidad</th><th scope="col">Estado</th><th scope="col">Acciones</th></tr></thead>
                    <tbody><c:forEach var="p" items="${page.registros()}">
                        <c:url var="detail" value="/odontologos"><c:param name="vista" value="detalle"/><c:param name="id" value="${p.id()}"/></c:url>
                        <tr><th scope="row"><span class="od-person"><layout:patientAvatar firstName="${p.nombres()}" lastName="${p.apellidos()}"/><span><c:out value="${p.nombres()}"/> <c:out value="${p.apellidos()}"/></span></span></th>
                            <td><c:out value="${p.cop()}"/></td><td><c:out value="${p.especialidad()}"/></td><td><span class="status-badge od-status" data-active="${p.activo()}">${p.activo() ? 'Activo' : 'Inactivo'}</span></td>
                            <td><div class="od-actions"><a class="oc-action-link oc-record-action" href="<c:out value='${detail}'/>">Ver ficha <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
                                <c:if test="${canWrite}"><c:url var="edit" value="/odontologos"><c:param name="vista" value="editar"/><c:param name="id" value="${p.id()}"/></c:url><a class="oc-action-link" href="<c:out value='${edit}'/>">Editar</a></c:if></div></td></tr>
                    </c:forEach></tbody>
                </table>
            </div>
        </c:otherwise></c:choose>
        <c:if test="${pageNumber gt 1 or page.siguiente()}"><nav class="od-actions od-pagination" aria-label="Paginación">
            <span class="oc-page-label" aria-current="page">Página ${pageNumber}</span>
            <c:if test="${pageNumber gt 1}"><c:url var="prev" value="/odontologos"><c:param name="pagina" value="${pageNumber - 1}"/><c:param name="q" value="${q}"/><c:param name="especialidad" value="${selectedEspecialidad}"/><c:param name="activo" value="${selectedEstado}"/></c:url>
<a class="btn btn-outline-secondary" href="<c:out value='${prev}'/>">Anterior</a></c:if>
            <c:if test="${page.siguiente()}"><c:url var="next" value="/odontologos"><c:param name="pagina" value="${pageNumber + 1}"/><c:param name="q" value="${q}"/><c:param name="especialidad" value="${selectedEspecialidad}"/><c:param name="activo" value="${selectedEstado}"/></c:url>
<a class="btn btn-outline-secondary" href="<c:out value='${next}'/>">Siguiente</a></c:if>
        </nav></c:if>
    </section>
</layout:privateLayout>
