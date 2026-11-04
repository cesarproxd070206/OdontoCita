<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Pacientes" section="pacientes">
    <section class="surface content-card patient-panel" aria-labelledby="patient-list-title">
        <div class="patient-heading">
            <div>
                <p class="eyebrow">Directorio del consultorio</p>
                <h1 id="patient-list-title">Pacientes</h1>
                <p class="muted mb-0">Consulta y encuentra fichas por DNI, nombres o apellidos.</p>
            </div>
            <c:if test="${canWrite}">
                <a class="btn access-button patient-action" href="<c:url value='/pacientes?vista=nuevo'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Registrar paciente</a>
            </c:if>
        </div>
        <form class="patient-search oc-module-toolbar" action="<c:url value='/pacientes'/>" method="get" role="search" aria-label="Directorio de pacientes">
            <div class="patient-search-field">
                <label class="form-label" for="q">Buscar paciente</label>
                <div class="patient-search-input">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#search'/>"/></svg>
                    <input class="form-control" type="search" id="q" name="q" maxlength="161"
                           placeholder="DNI o nombre" value="<c:out value='${query}'/>">
                </div>
            </div>
            <button class="btn btn-outline-secondary" type="submit">Buscar</button>
            <c:if test="${not empty query}">
                <a class="oc-action-link" href="<c:url value='/pacientes'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#close'/>"/></svg> Limpiar búsqueda</a>
            </c:if>
        </form>
        <c:choose>
            <c:when test="${empty patients}">
                <div class="patient-empty" role="status">
                    <span class="patient-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#search'/>"/></svg></span>
                    <h2>No se encontraron pacientes</h2>
                    <p class="muted mb-0">${empty query ? 'Esta página no contiene fichas.' : 'Revisa los datos de búsqueda o prueba con otro término.'}</p>
                </div>
            </c:when>
            <c:otherwise>
                <p class="oc-table-hint" id="patients-scroll-hint">Si faltan columnas, desplaza la tabla hacia los lados.</p>
                <div class="table-responsive oc-table-region" tabindex="0" role="region" aria-label="Tabla de pacientes" aria-describedby="patients-scroll-hint">
                    <table class="table align-middle patient-table">
                        <caption class="visually-hidden">Nombre, DNI, teléfono y ficha de cada paciente</caption>
                        <thead><tr><th scope="col">Paciente</th><th scope="col">DNI</th><th scope="col">Teléfono</th><th scope="col">Ficha</th></tr></thead>
                        <tbody>
                            <c:forEach var="patient" items="${patients}">
                                <c:url var="detalleUrl" value="/pacientes"><c:param name="vista" value="detalle"/><c:param name="id" value="${patient.id}"/></c:url>
                                <tr>
                                    <th scope="row"><div class="patient-person"><layout:patientAvatar firstName="${patient.nombres}" lastName="${patient.apellidos}"/>
                                        <span><c:out value='${patient.nombres}'/> <c:out value='${patient.apellidos}'/></span></div></th>
                                    <td class="patient-number"><c:out value='${patient.dni}'/></td>
                                    <td class="patient-number"><c:out value="${patient.telefono}" default="Sin registrar"/></td>
                                    <td><a class="oc-action-link patient-row-link oc-record-action" href="<c:out value='${detalleUrl}'/>"
                                           aria-label="Ver ficha de <c:out value='${patient.nombres}'/> <c:out value='${patient.apellidos}'/>">Ver ficha <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a></td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
        <nav class="patient-pagination" aria-label="Páginas de pacientes">
            <span class="patient-page oc-page-label" aria-current="page">Página <c:out value='${pageNumber}'/></span>
            <div class="patient-actions">
                <c:if test="${pageNumber gt 1}">
                    <c:url var="previous" value="/pacientes"><c:param name="q" value="${query}"/><c:param name="pagina" value="${pageNumber - 1}"/></c:url>
                    <a class="btn btn-outline-secondary patient-action" href="<c:out value='${previous}'/>" rel="prev"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Anterior</a>
                </c:if>
                <c:if test="${hasNext}">
                    <c:url var="next" value="/pacientes"><c:param name="q" value="${query}"/><c:param name="pagina" value="${pageNumber + 1}"/></c:url>
                    <a class="btn btn-outline-secondary patient-action" href="<c:out value='${next}'/>" rel="next">Siguiente <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
                </c:if>
            </div>
        </nav>
    </section>
</layout:privateLayout>
