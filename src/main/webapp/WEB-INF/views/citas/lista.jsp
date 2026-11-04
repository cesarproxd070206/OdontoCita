<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Citas odontológicas" section="citas">
    <section class="surface content-card" aria-labelledby="cita-list-title">
        <div class="cita-heading cita-section-heading">
            <div><p class="eyebrow">Agenda del consultorio</p><h1 id="cita-list-title">Agenda de citas</h1>
                <p class="muted mb-0">Consulta los turnos y filtra la agenda por fecha, paciente, profesional o estado.</p></div>
            <c:if test="${canWrite}">
                <div class="cita-actions">
                    <a class="btn btn-outline-secondary cita-link" href="<c:url value='/citas?vista=disponibilidad'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#clock'/>"/></svg> Ver disponibilidad</a>
                    <a class="btn access-button cita-link" href="<c:url value='/citas?vista=nuevo'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Registrar cita</a>
                </div>
            </c:if>
        </div>
        <form class="cita-filters oc-module-toolbar" action="<c:url value='/citas'/>" method="get" aria-label="Filtros de la agenda">
            <div class="cita-grid">
                <div>
                    <label class="form-label" for="fecha">Fecha</label>
                    <input class="form-control" type="date" id="fecha" name="fecha" value="<c:out value='${selectedDate}'/>">
                </div>
                <layout:citaSelect field="paciente" label="Paciente" options="${choices.patients}" selected="${selectedPatient}" mandatory="false"/>
                <layout:citaSelect field="odontologo" label="Odontólogo" options="${choices.dentists}" selected="${selectedDentist}" mandatory="false"/>
                <div><label class="form-label" for="estado">Estado</label>
                    <select class="form-select" id="estado" name="estado">
                        <option value="">Todos</option>
                        <c:forEach var="status" items="${states}">
                            <option value="<c:out value='${status}'/>" ${selectedStatus eq status.toString() ? 'selected' : ''}>${status.toString() eq 'NO_ASISTIO' ? 'NO ASISTIÓ' : status}</option>
                        </c:forEach>
                    </select>
                </div>
            </div>
            <div class="cita-actions cita-filter-actions"><button class="btn btn-outline-secondary cita-link" type="submit"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#search'/>"/></svg> Filtrar</button>
                <a class="oc-action-link" href="<c:url value='/citas'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#close'/>"/></svg> Limpiar filtros</a></div>
        </form>
        <c:choose>
            <c:when test="${empty page.rows}">
                <div class="cita-empty" role="status"><span class="cita-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg></span><h2>No hay citas en esta página</h2><p class="muted mb-0">Prueba con otros filtros o consulta otra página de la agenda.</p></div>
            </c:when>
            <c:otherwise>
                <p class="oc-table-hint" id="agenda-scroll-hint">Si faltan columnas, desplaza la tabla hacia los lados.</p>
                <div class="table-responsive oc-table-region" tabindex="0" role="region" aria-label="Tabla de citas" aria-describedby="agenda-scroll-hint">
                    <table class="table align-middle cita-table">
                        <caption class="visually-hidden">Fecha, horario, paciente, profesional, estado y ficha de cada cita</caption>
                        <thead><tr><th scope="col">Fecha y hora</th><th scope="col">Paciente</th><th scope="col">Odontólogo</th><th scope="col">Estado</th><th scope="col">Ficha</th></tr></thead>
                        <tbody><c:forEach var="item" items="${page.rows}">
                            <c:url var="detail" value="/citas"><c:param name="vista" value="detalle"/><c:param name="id" value="${item.id}"/></c:url>
                            <tr>
                                <th scope="row"><span class="cita-date"><layout:localDate value="${item.fecha}"/></span><span class="cita-time"><c:out value='${item.horaInicio}'/>–<c:out value='${item.horaFin}'/></span></th>
                                <td><span class="cita-person"><layout:patientAvatar firstName="${item.paciente.nombres}" lastName="${item.paciente.apellidos}"/>
    <span><c:out value='${item.paciente.nombres}'/> <c:out value='${item.paciente.apellidos}'/></span></span></td>
                                <td><span class="cita-person"><layout:patientAvatar firstName="${item.odontologo.nombres}" lastName="${item.odontologo.apellidos}"/>
    <span><c:out value='${item.odontologo.nombres}'/> <c:out value='${item.odontologo.apellidos}'/></span></span></td>
                                <td><span class="status-badge" data-status="<c:out value='${item.estado}'/>">${item.estado.toString() eq 'NO_ASISTIO' ? 'NO ASISTIÓ' : item.estado}</span></td>
                                <td><a class="oc-action-link cita-row-link oc-record-action" href="<c:out value='${detail}'/>" aria-label="Ver ficha de cita <c:out value='${item.id}'/>">Ver ficha <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a></td>
                            </tr>
                        </c:forEach></tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
        <nav class="cita-heading cita-pagination" aria-label="Páginas de citas">
            <span class="oc-page-label" aria-current="page">Página <c:out value='${pageNumber}'/></span>
            <div class="cita-actions">
                <c:if test="${pageNumber gt 1}">
                    <c:url var="prev" value="/citas">
                        <c:param name="fecha" value="${selectedDate}"/>
                        <c:param name="paciente" value="${selectedPatient}"/>
                        <c:param name="odontologo" value="${selectedDentist}"/>
                        <c:param name="estado" value="${selectedStatus}"/>
                        <c:param name="pagina" value="${pageNumber - 1}"/>
                    </c:url>
                    <a class="btn btn-outline-secondary cita-link" href="<c:out value='${prev}'/>" rel="prev"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Anterior</a>
                </c:if>
                <c:if test="${page.hasNext}">
                    <c:url var="next" value="/citas">
                        <c:param name="fecha" value="${selectedDate}"/>
                        <c:param name="paciente" value="${selectedPatient}"/>
                        <c:param name="odontologo" value="${selectedDentist}"/>
                        <c:param name="estado" value="${selectedStatus}"/>
                        <c:param name="pagina" value="${pageNumber + 1}"/>
                    </c:url>
                    <a class="btn btn-outline-secondary cita-link" href="<c:out value='${next}'/>" rel="next"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg> Siguiente</a>
                </c:if>
            </div>
        </nav>
    </section>
</layout:privateLayout>
