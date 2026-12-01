<c:set var="u" value="${sessionScope.usuario}"/>
<c:set var="titulo" value="${u.odontologo ? 'Mi agenda' : 'Agenda'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- El filtro de odontólogo se conserva al pasar de un día a otro (el odontólogo no lo necesita: ve solo lo suyo) --%>
<c:set var="filtro" value="${not u.odontologo and not empty idOdontologo ? '&odontologo=' += idOdontologo : ''}"/>

<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <h1 class="h3 mb-0">${titulo}</h1>
    <c:if test="${puedeEditar}">
        <a class="btn btn-odonto" href="${ctx}/citas?accion=nueva&amp;fecha=${fecha}${fn:escapeXml(filtro)}">
            <i class="bi bi-calendar-plus" aria-hidden="true"></i> Nueva cita</a>
    </c:if>
</div>

<%-- Filtros: día y odontólogo. Es un GET: la URL se puede guardar o compartir --%>
<form method="get" action="${ctx}/citas" class="card border-0 shadow-sm mb-3">
    <div class="card-body d-flex flex-wrap align-items-end gap-2">
        <div class="btn-group" role="group" aria-label="Cambiar de día">
            <a class="btn btn-outline-secondary" href="${ctx}/citas?fecha=${fecha.minusDays(1)}${fn:escapeXml(filtro)}">
                <i class="bi bi-chevron-left" aria-hidden="true"></i><span class="visually-hidden">Día anterior</span></a>
            <a class="btn btn-outline-secondary ${esHoy ? 'active' : ''}" href="${ctx}/citas?${fn:escapeXml(fn:substringAfter(filtro, '&'))}"
               ${esHoy ? 'aria-current="date"' : ''}>Hoy</a>
            <a class="btn btn-outline-secondary" href="${ctx}/citas?fecha=${fecha.plusDays(1)}${fn:escapeXml(filtro)}">
                <i class="bi bi-chevron-right" aria-hidden="true"></i><span class="visually-hidden">Día siguiente</span></a>
        </div>
        <div>
            <label for="fecha" class="form-label small text-secondary mb-1">Fecha</label>
            <input type="date" class="form-control" id="fecha" name="fecha" value="${fecha}">
        </div>
        <c:if test="${not u.odontologo}">
            <div class="filtro-odontologo">
                <label for="odontologo" class="form-label small text-secondary mb-1">Odontólogo</label>
                <select class="form-select" id="odontologo" name="odontologo">
                    <option value="">Todos</option>
                    <c:forEach var="o" items="${odontologos}">
                        <option value="${o.id}" ${o.id == idOdontologo ? 'selected' : ''}><c:out value="${o.nombreCompleto}"/></option>
                    </c:forEach>
                </select>
            </div>
        </c:if>
        <button type="submit" class="btn btn-outline-primary"><i class="bi bi-search" aria-hidden="true"></i> Ver</button>
    </div>
</form>

<div class="d-flex flex-wrap justify-content-between align-items-baseline gap-2 mb-2">
    <h2 class="h5 mb-0">${fechaTexto}<c:if test="${esHoy}"> <span class="badge text-bg-light border">Hoy</span></c:if></h2>
    <p class="small text-secondary mb-0" role="status">
        ${fn:length(citas) += (fn:length(citas) == 1 ? ' cita · ' : ' citas · ') += programadas += (programadas == 1 ? ' programada' : ' programadas')}
    </p>
</div>
<c:if test="${not empty idOdontologo}">
    <p class="small mb-3">
        <i class="bi bi-clock" aria-hidden="true"></i>
        <c:choose>
            <c:when test="${empty horarioDia}">No hay horario de atención este día.</c:when>
            <c:otherwise>Horario de atención: ${horarioDia}</c:otherwise>
        </c:choose>
    </p>
</c:if>

<div class="card border-0 shadow-sm">
    <c:choose>
        <c:when test="${empty citas}">
            <div class="card-body text-center py-5" role="status">
                <i class="bi bi-calendar-x fs-1 text-secondary" aria-hidden="true"></i>
                <p class="mt-2 mb-0 text-secondary">No hay citas este día.</p>
                <c:if test="${puedeEditar}">
                    <a class="btn btn-sm btn-outline-primary mt-3" href="${ctx}/citas?accion=nueva&amp;fecha=${fecha}${fn:escapeXml(filtro)}">Agendar una cita</a>
                </c:if>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table align-middle mb-0 tabla-agenda">
                    <caption class="visually-hidden">Citas del ${fechaTexto}, ordenadas por hora</caption>
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Hora</th>
                        <th scope="col">Paciente</th>
                        <c:if test="${empty idOdontologo}"><th scope="col">Odontólogo</th></c:if>
                        <th scope="col">Motivo</th>
                        <th scope="col">Estado</th>
                        <th scope="col"><span class="visually-hidden">Acciones</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="c" items="${citas}">
                        <tr class="cita-${c.estado}">
                            <td class="text-nowrap fw-semibold">${c.horasTexto}</td>
                            <td>
                                <a href="${ctx}/pacientes?accion=ver&amp;id=${c.paciente.id}" class="link-body-emphasis"><c:out value="${c.paciente.nombreCompleto}"/></a>
                                <%-- Las alergias son un dato clínico: solo las ve el odontólogo --%>
                                <c:if test="${u.odontologo and not empty c.paciente.alergias}">
                                    <span class="badge text-bg-warning ms-1"><i class="bi bi-exclamation-triangle" aria-hidden="true"></i>
                                        Alergias: <c:out value="${c.paciente.alergias}"/></span>
                                </c:if>
                            </td>
                            <c:if test="${empty idOdontologo}"><td><c:out value="${c.odontologo.nombreCompleto}"/></td></c:if>
                            <td class="text-secondary"><c:out value="${c.motivo}"/></td>
                            <td>
                                <span class="badge estado-${c.estado}">${c.estado.texto}</span>
                                <c:if test="${not empty c.motivoCancelacion}">
                                    <div class="small text-secondary"><c:out value="${c.motivoCancelacion}"/></div>
                                    <div class="small text-secondary">Por <c:out value="${c.canceladoPor.nombreVisible}"/> el ${c.canceladoEnTexto}</div>
                                </c:if>
                            </td>
                                <td class="text-end">
                                    <div class="d-inline-flex flex-wrap justify-content-end gap-1">
                                        <%-- Odontólogo: atiende su cita desde que empieza (RN04) --%>
                                        <c:if test="${u.odontologo and c.puedeAtender(ahora)}">
                                            <a class="btn btn-sm btn-odonto" href="${ctx}/atenciones?accion=registrar&amp;cita=${c.id}">
                                                <i class="bi bi-clipboard2-pulse" aria-hidden="true"></i> Atender</a>
                                        </c:if>
                                        <c:if test="${c.estado == 'ATENDIDA'}">
                                            <a class="btn btn-sm btn-outline-success" href="${ctx}/atenciones?accion=ver&amp;cita=${c.id}">
                                                <i class="bi bi-clipboard2-check" aria-hidden="true"></i> Ver atención</a>
                                        </c:if>
                                        <c:if test="${puedeEditar}">
                                        <c:if test="${c.programada}">
                                            <a class="btn btn-sm btn-outline-secondary" href="${ctx}/citas?accion=reprogramar&amp;id=${c.id}">
                                                <i class="bi bi-calendar-event" aria-hidden="true"></i> Reprogramar</a>
                                        </c:if>
                                        <c:if test="${c.puedeCancelar(ahora)}">
                                            <a class="btn btn-sm btn-outline-danger" href="${ctx}/citas?accion=cancelar&amp;id=${c.id}">
                                                <i class="bi bi-x-circle" aria-hidden="true"></i> Cancelar</a>
                                        </c:if>
                                        <c:if test="${c.puedeMarcarInasistencia(ahora)}">
                                            <form method="post" action="${ctx}/citas" class="m-0"
                                                  onsubmit="return confirm('¿Marcar que el paciente no asistió? Ya no se podrá cambiar.');">
                                                <input type="hidden" name="_csrf" value="${csrf}">
                                                <input type="hidden" name="accion" value="inasistencia">
                                                <input type="hidden" name="id" value="${c.id}">
                                                <input type="hidden" name="volver" value="${fecha}">
                                                <button type="submit" class="btn btn-sm btn-outline-dark">
                                                    <i class="bi bi-person-x" aria-hidden="true"></i> No asistió</button>
                                            </form>
                                        </c:if>
                                        </c:if>
                                    </div>
                                </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%-- Leyenda: cada estado tiene color y nombre (el color solo no basta) --%>
<ul class="list-inline small text-secondary mt-2 mb-0" aria-label="Estados de la cita">
    <li class="list-inline-item"><span class="badge estado-PROGRAMADA">Programada</span> por atender</li>
    <li class="list-inline-item"><span class="badge estado-ATENDIDA">Atendida</span></li>
    <li class="list-inline-item"><span class="badge estado-CANCELADA">Cancelada</span> no ocupa la hora</li>
    <li class="list-inline-item"><span class="badge estado-NO_ASISTIO">No asistió</span></li>
</ul>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
