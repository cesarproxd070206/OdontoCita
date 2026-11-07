<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Tratamientos" section="tratamientos">
    <header class="surface content-card oc-profile-header tr-heading">
        <div>
            <p class="eyebrow">Catálogo clínico</p><h1>Tratamientos</h1>
            <p class="muted mb-0">Gestiona los tratamientos del consultorio, sus precios y su disponibilidad para nuevas atenciones.</p>
        </div>
        <a class="btn access-button" href="<c:url value='/tratamientos?vista=nuevo'/>"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Registrar tratamiento</a>
    </header>
    <section class="overview-metrics tr-metrics" aria-label="Resumen del catálogo">
        <layout:dashboardMetric label="Total de tratamientos" value="${indicadores.total()}" description="En el catálogo" icon="activity"/>
        <layout:dashboardMetric label="Activos" value="${indicadores.activos()}" description="Disponibles para atenciones" icon="plus"/>
        <layout:dashboardMetric label="Inactivos" value="${indicadores.inactivos()}" description="Fuera del selector clínico" icon="cancelled"/>
    </section>
    <section class="surface content-card" aria-labelledby="tr-list-title">
    <h2 id="tr-list-title">Catálogo de tratamientos</h2>
    <form class="oc-module-toolbar tr-filters" method="get" action="<c:url value='/tratamientos'/>" role="search" aria-label="Filtros del catálogo">
        <div>
            <label class="form-label" for="q">Buscar tratamiento</label>
            <input class="form-control" type="search" id="q" name="q" maxlength="250" placeholder="Nombre o descripción" value="<c:out value='${q}'/>">
        </div>
        <div>
            <label class="form-label" for="activo">Estado</label>
            <select class="form-select" id="activo" name="activo">
                <option value="">Todos</option>
                <option value="true" ${filtro eq 'true' ? 'selected' : ''}>Activos</option>
                <option value="false" ${filtro eq 'false' ? 'selected' : ''}>Inactivos</option>
            </select>
        </div>
        <div class="tr-actions">
            <button type="submit" class="btn access-button"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#search'/>"/></svg> Buscar</button>
            <a class="oc-action-link" href="<c:url value='/tratamientos'/>">Limpiar filtros</a>
        </div>
    </form>
        <c:choose>
            <c:when test="${empty pagina.tratamientos()}">
                <div class="tr-empty">
                    <svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg>
                    <h3>No se encontraron tratamientos</h3>
                    <p class="muted mb-0">${empty q and empty filtro ? 'Registra un tratamiento o vuelve a la primera página.' : 'Prueba con otros términos o limpia los filtros.'}</p>
                </div>
            </c:when>
            <c:otherwise>
                <p class="oc-table-hint" id="tr-table-hint">Desliza para ver todas las columnas.</p>
                <div class="table-responsive oc-table-region" role="region" aria-label="Resultados del catálogo" tabindex="0">
                    <table class="table table-hover align-middle mb-0 tr-table">
                        <thead><tr><th scope="col">Tratamiento</th><th scope="col" class="text-end">Precio</th><th scope="col">Estado</th><th scope="col">Acciones</th></tr></thead>
                        <tbody>
                            <c:forEach var="t" items="${pagina.tratamientos()}">
                                <c:url var="editar" value="/tratamientos">
                                    <c:param name="vista" value="editar"/><c:param name="id" value="${t.id}"/>
                                </c:url>
                                <tr>
                                    <th scope="row">
                                        <c:out value="${t.nombre}"/>
                                        <c:if test="${not empty t.descripcion}"><span class="d-block muted small fw-normal"><c:out value="${t.descripcion}"/></span></c:if>
                                    </th>
                                    <td class="text-end text-nowrap tr-price"><fmt:setLocale value="es_PE" scope="page"/>S/ <fmt:formatNumber value="${t.precio}" pattern="#,##0.00"/></td>
                                    <td><span class="tr-status ${t.activo ? 'tr-status-active' : ''}">${t.activo ? 'Activo' : 'Inactivo'}</span></td>
                                    <td>
                                        <div class="tr-actions">
                                            <a class="oc-action-link" href="<c:out value='${editar}'/>"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#edit'/>"/></svg> Editar</a>
                                            <form method="post" action="<c:url value='/tratamientos'/>">
                                                <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="accion" value="estado">
                                                <input type="hidden" name="id" value="${t.id}">
                                                <input type="hidden" name="activo" value="${not t.activo}">
                                                <button class="btn btn-outline-secondary btn-sm" type="submit">${t.activo ? 'Desactivar' : 'Activar'}</button>
                                            </form>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
        <c:if test="${numero gt 1 or pagina.siguiente()}">
            <nav class="d-flex flex-wrap align-items-center gap-3 mt-3" aria-label="Páginas de tratamientos">
                <c:if test="${numero gt 1}">
                    <c:url var="anterior" value="/tratamientos">
                        <c:param name="q" value="${q}"/><c:param name="activo" value="${filtro}"/><c:param name="pagina" value="${numero - 1}"/>
                    </c:url>
                    <a class="btn btn-outline-secondary" href="<c:out value='${anterior}'/>">Anterior</a>
                </c:if>
                <span>Página <c:out value="${numero}"/></span>
                <c:if test="${pagina.siguiente()}">
                    <c:url var="siguiente" value="/tratamientos">
                        <c:param name="q" value="${q}"/><c:param name="activo" value="${filtro}"/><c:param name="pagina" value="${numero + 1}"/>
                    </c:url>
                    <a class="btn btn-outline-secondary" href="<c:out value='${siguiente}'/>">Siguiente</a>
                </c:if>
            </nav>
        </c:if>
    </section>
</layout:privateLayout>
