<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Disponibilidad" section="citas">
    <a class="oc-action-link" href="<c:url value='/citas'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#back'/>"/></svg> Volver a la agenda</a>
    <section class="surface content-card" aria-labelledby="availability-title">
        <p class="eyebrow">Planificación clínica</p>
        <h1 id="availability-title">Disponibilidad</h1>
        <p class="muted">Selecciona una fecha y un odontólogo. Si eliges un paciente, también se descuentan sus citas programadas.</p>
        <c:if test="${not empty error}"><p class="alert alert-danger" role="alert"><c:out value='${error}'/></p></c:if>
        <form class="cita-filters oc-module-toolbar mb-0" method="get" action="<c:url value='/citas'/>">
            <input type="hidden" name="vista" value="disponibilidad">
            <div class="cita-grid">
                <layout:citaSelect field="odontologo" label="Odontólogo" options="${choices.dentists}" selected="${selectedDentist}" mandatory="true"/>
                <div>
                    <label class="form-label" for="fecha">Fecha <span class="cita-required" aria-hidden="true">*</span></label>
                    <input class="form-control" type="date" id="fecha" name="fecha" value="<c:out value='${selectedDate}'/>" required>
                </div>
                <layout:citaSelect field="paciente" label="Paciente (opcional)" options="${choices.patients}" selected="${selectedPatient}" mandatory="false"/>
            </div>
            <button class="btn access-button cita-link mt-3" type="submit"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#search'/>"/></svg> Consultar horarios</button>
        </form>
    </section>
    <c:if test="${intervals ne null}">
        <section class="surface content-card" aria-labelledby="slots-title">
            <div class="cita-heading cita-section-heading">
                <div><p class="eyebrow">Agenda del día</p><h2 id="slots-title">Franjas libres</h2><p class="muted mb-0"><c:forEach var="professional" items="${choices.dentists}"><c:if test="${professional.id eq selectedDentist}"><c:out value="${professional.nombres}"/> <c:out value="${professional.apellidos}"/> · </c:if></c:forEach><layout:localDate value="${selectedDate}"/></p></div>
                <c:if test="${not empty intervals}">
                    <c:url var="newUrl" value="/citas"><c:param name="vista" value="nuevo"/>
                        <c:param name="fecha" value="${selectedDate}"/><c:param name="paciente" value="${selectedPatient}"/>
                        <c:param name="odontologo" value="${selectedDentist}"/>
                    </c:url>
                    <a class="btn access-button cita-link" href="<c:out value='${newUrl}'/>"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#plus'/>"/></svg> Registrar para esta fecha</a>
                </c:if>
            </div>
            <c:choose>
                <c:when test="${empty intervals}">
                    <div class="cita-empty" role="status"><span class="cita-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg></span><h2>No quedan franjas disponibles</h2><p class="muted mb-0">Selecciona otra fecha o consulta la agenda de otro profesional.</p></div>
                </c:when>
                <c:otherwise>
                    <ul class="cita-grid cita-slots" aria-label="Horarios disponibles">
                        <c:forEach var="interval" items="${intervals}">
                            <li><span class="cita-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#clock'/>"/></svg></span>
                                <span><strong><c:out value='${interval.start}'/>–<c:out value='${interval.end}'/></strong><span class="status-badge">Libre</span></span>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>
</layout:privateLayout>
