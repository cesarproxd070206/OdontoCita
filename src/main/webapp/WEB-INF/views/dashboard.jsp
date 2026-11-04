<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Panel inicial" section="dashboard">
    <section class="surface overview-welcome" aria-labelledby="dashboard-title">
        <div>
            <p class="eyebrow">Resumen del consultorio</p>
            <h1 id="dashboard-title">Hola, <c:out value='${requestScope.username}'/></h1>
            <p class="muted mb-0">${canWrite ? 'Consulta la agenda y la actividad del consultorio.' : 'Consulta tus citas y la actividad de tu agenda.'}</p>
        </div>
        <div class="overview-welcome-meta">
            <span class="overview-mark" aria-hidden="true"><img src="<c:url value='/assets/img/favicon.svg'/>" width="42" height="42" alt=""></span>
            <p class="overview-date"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg> <span><c:out value='${currentDate}'/></span></p>
        </div>
    </section>

    <c:if test="${empty overview}">
        <p class="alert alert-danger mb-0" role="alert">
            No pudimos cargar el resumen en este momento. Puedes volver a intentar o usar los accesos rápidos.
        </p>
    </c:if>
    <c:if test="${not empty overview}">
        <section class="overview-metrics" aria-label="Indicadores de actividad">
            <c:choose>
                <c:when test="${canWrite}">
                    <layout:dashboardMetric label="Pacientes activos" value="${overview.activePatients}" description="Total del consultorio" icon="patients"/>
                </c:when>
                <c:otherwise>
                    <layout:dashboardMetric label="Pacientes activos vinculados" value="${overview.activePatients}" description="Con citas en tu agenda" icon="patients"/>
                </c:otherwise>
            </c:choose>
            <layout:dashboardMetric label="Programadas para hoy" value="${overview.scheduledToday}" description="Citas en la fecha actual" icon="calendar"/>
            <layout:dashboardMetric label="Próximas pendientes" value="${overview.upcomingCount}" description="Programadas desde ahora" icon="clock"/>
            <layout:dashboardMetric label="Citas canceladas" value="${overview.cancelled}" description="Histórico de cancelaciones" icon="cancelled"/>
        </section>
    </c:if>

    <div class="overview-grid ${empty overview ? 'overview-grid-single' : ''}">
        <section class="surface overview-panel overview-quick" aria-labelledby="quick-title">
            <h2 id="quick-title">Accesos rápidos</h2>
            <div class="overview-actions">
                <c:if test="${canWrite}">
                    <a class="overview-action" data-kind="create" href="<c:url value='/pacientes?vista=nuevo'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg><span>Registrar paciente</span><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
                </c:if>
                <a class="overview-action" href="<c:url value='/pacientes'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#patients'/>"/></svg><span>Consultar pacientes</span><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
                <c:if test="${canWrite}">
                    <a class="overview-action" data-kind="create" href="<c:url value='/citas?vista=nuevo'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg><span>Registrar cita</span><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
                </c:if>
                <a class="overview-action" href="<c:url value='/citas'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg><span>Consultar agenda</span><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
                <c:if test="${canWrite}">
                    <a class="overview-action" href="<c:url value='/citas?vista=disponibilidad'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#clock'/>"/></svg><span>Ver disponibilidad</span><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
                </c:if>
            </div>
        </section>

        <c:if test="${not empty overview}">
            <section class="surface overview-panel overview-agenda" aria-labelledby="upcoming-title">
                <div class="overview-panel-heading">
                    <div><p class="eyebrow">Agenda</p><h2 id="upcoming-title">Próximas citas</h2>
                        <p class="muted small mb-0">Hasta cinco citas en orden cronológico.</p></div>
                    <a class="btn btn-outline-secondary" href="<c:url value='/citas'/>">Ver agenda</a>
                </div>
                <c:choose>
                    <c:when test="${empty overview.upcoming}">
                        <div class="overview-empty">
                            <span class="overview-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg></span>
                            <p class="overview-empty-title">No hay próximas citas programadas</p>
                            <p class="muted mb-0">Las reservas pendientes aparecerán aquí al registrarse.</p>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <p class="oc-table-hint" id="upcoming-scroll-hint">Si faltan columnas, desplaza la tabla hacia los lados.</p>
                        <div class="table-responsive oc-table-region" tabindex="0" role="region" aria-label="Tabla de próximas citas" aria-describedby="upcoming-scroll-hint">
                            <table class="table align-middle overview-table">
                                <caption class="visually-hidden">Hasta cinco citas próximas, en orden cronológico</caption>
                                <thead><tr><th scope="col">Paciente</th><th scope="col">Odontólogo</th><th scope="col">Fecha y hora</th><th scope="col">Estado</th><th scope="col">Ficha</th></tr></thead>
                                <tbody>
                                    <c:forEach var="item" items="${overview.upcoming}">
                                        <c:url var="upcomingUrl" value="/citas"><c:param name="vista" value="detalle"/><c:param name="id" value="${item.id}"/></c:url>
                                        <tr>
                                            <th scope="row" class="overview-patient"><c:out value='${item.patient}'/></th>
                                            <td class="overview-dentist"><c:out value='${item.dentist}'/></td>
                                            <td class="overview-schedule"><strong><c:out value='${item.date}'/></strong><span class="overview-time"><c:out value='${item.start}'/>–<c:out value='${item.end}'/></span></td>
                                            <td><span class="status-badge overview-status" data-status="<c:out value='${item.status}'/>"><c:out value='${item.status}'/></span></td>
                                            <td><a class="oc-action-link overview-detail-link" href="<c:out value='${upcomingUrl}'/>" aria-label="Ver ficha de cita <c:out value='${item.id}'/>">Ver ficha <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a></td>
                                        </tr>
                                    </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>
        </c:if>

        <c:if test="${not empty overview}">
            <section class="surface overview-panel overview-activity" aria-labelledby="activity-title">
                <p class="eyebrow">Seguimiento</p>
                <h2 id="activity-title">Actividad clínica</h2>
                <p class="muted">Citas registradas recientemente.</p>
                <c:choose>
                    <c:when test="${empty overview.activity}">
                        <div class="overview-empty">
                            <span class="overview-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg></span>
                            <p class="overview-empty-title">Aún no hay actividad en la agenda</p>
                            <p class="muted mb-0">Aquí se mostrarán los registros recientes de citas.</p>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <ol class="overview-feed">
                            <c:forEach var="event" items="${overview.activity}">
                                <c:url var="activityUrl" value="/citas"><c:param name="vista" value="detalle"/><c:param name="id" value="${event.id}"/></c:url>
                                <li>
                                    <span class="overview-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg></span>
                                    <div class="overview-event">
                                        <span class="overview-event-label">Cita registrada</span>
                                        <a class="oc-action-link" href="<c:out value='${activityUrl}'/>" aria-label="Ver cita registrada de <c:out value='${event.patient}'/>"><c:out value='${event.patient}'/></a>
                                        <span class="overview-time"><c:out value='${event.timestamp}'/></span>
                                    </div>
                                </li>
                            </c:forEach>
                        </ol>
                    </c:otherwise>
                </c:choose>
            </section>
        </c:if>
    </div>
</layout:privateLayout>
