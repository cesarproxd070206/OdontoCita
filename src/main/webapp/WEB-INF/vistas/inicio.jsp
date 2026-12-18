<c:set var="titulo" value="Inicio"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="u" value="${sessionScope.usuario}"/>

<div class="d-flex flex-wrap justify-content-between align-items-end mb-4">
    <div>
        <h1 class="h3 mb-1">Hola, <c:out value="${u.nombre}"/></h1>
        <p class="text-secondary mb-0">${hoy}</p>
    </div>
    <span class="badge text-bg-light border fs-6 fw-normal"><i class="bi bi-person-badge"></i> ${u.rolTexto}</span>
</div>

<%-- Tarjetas de cifras: cada rol ve las suyas --%>
<div class="row g-3 mb-4">
    <div class="col-sm-6 col-lg-3">
        <div class="card tarjeta-cifra border-0 shadow-sm h-100">
            <div class="card-body d-flex align-items-center gap-3">
                <div class="icono"><i class="bi bi-calendar-check"></i></div>
                <div>
                    <div class="text-secondary small">${u.odontologo ? 'Mis citas por atender hoy' : 'Citas por atender hoy'}</div>
                    <div class="fs-3 fw-semibold">${programadasHoy}</div>
                </div>
            </div>
        </div>
    </div>
    <div class="col-sm-6 col-lg-3">
        <div class="card tarjeta-cifra border-0 shadow-sm h-100">
            <div class="card-body d-flex align-items-center gap-3">
                <div class="icono"><i class="bi bi-check2-circle"></i></div>
                <div>
                    <div class="text-secondary small">Atendidas hoy</div>
                    <div class="fs-3 fw-semibold">${atendidasHoy}</div>
                </div>
            </div>
        </div>
    </div>
    <c:if test="${not u.odontologo}">
        <div class="col-sm-6 col-lg-3">
            <div class="card tarjeta-cifra border-0 shadow-sm h-100">
                <div class="card-body d-flex align-items-center gap-3">
                    <div class="icono"><i class="bi bi-cash-coin"></i></div>
                    <div>
                        <%-- stretched-link: toda la tarjeta lleva a la lista de cobros --%>
                        <a class="text-secondary small stretched-link text-decoration-none" href="${pageContext.request.contextPath}/pagos">Atenciones por cobrar</a>
                        <div class="fs-3 fw-semibold">${porCobrar}</div>
                    </div>
                </div>
            </div>
        </div>
    </c:if>
    <c:choose>
        <c:when test="${u.admin}">
            <div class="col-sm-6 col-lg-3">
                <div class="card tarjeta-cifra border-0 shadow-sm h-100">
                    <div class="card-body d-flex align-items-center gap-3">
                        <div class="icono"><i class="bi bi-graph-up-arrow"></i></div>
                        <div>
                            <a class="text-secondary small stretched-link text-decoration-none" href="${pageContext.request.contextPath}/reportes">Ingresos del mes</a>
                            <div class="fs-3 fw-semibold">S/ <fmt:formatNumber value="${ingresosMes}" minFractionDigits="2" maxFractionDigits="2"/></div>
                        </div>
                    </div>
                </div>
            </div>
        </c:when>
        <c:when test="${u.recepcion}">
            <div class="col-sm-6 col-lg-3">
                <div class="card tarjeta-cifra border-0 shadow-sm h-100">
                    <div class="card-body d-flex align-items-center gap-3">
                        <div class="icono"><i class="bi bi-people"></i></div>
                        <div>
                            <div class="text-secondary small">Pacientes activos</div>
                            <div class="fs-3 fw-semibold">${pacientes}</div>
                        </div>
                    </div>
                </div>
            </div>
        </c:when>
    </c:choose>
</div>

<%-- Citas de hoy --%>
<div class="card border-0 shadow-sm">
    <div class="card-header bg-white fw-semibold d-flex justify-content-between align-items-center">
        <span><i class="bi bi-clock" aria-hidden="true"></i> ${u.odontologo ? 'Mis citas de hoy' : 'Citas de hoy'}</span>
        <a class="small fw-normal" href="${pageContext.request.contextPath}/citas">Ver la agenda <i class="bi bi-arrow-right" aria-hidden="true"></i></a>
    </div>
    <c:choose>
        <c:when test="${empty citasHoy}">
            <div class="card-body text-secondary">No hay citas para hoy.</div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Hora</th>
                        <th scope="col">Paciente</th>
                        <c:if test="${not u.odontologo}"><th scope="col">Odontólogo</th></c:if>
                        <th scope="col">Motivo</th>
                        <th scope="col">Estado</th>
                        <c:if test="${u.odontologo}"><th scope="col"><span class="visually-hidden">Acciones</span></th></c:if>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="c" items="${citasHoy}">
                        <tr>
                            <td class="text-nowrap">${c.horaInicio} – ${c.horaFin}</td>
                            <td>
                                <c:out value="${c.paciente.nombreCompleto}"/>
                                <%-- Las alergias son un dato clínico: solo las ve el odontólogo --%>
                                <c:if test="${u.odontologo and not empty c.paciente.alergias}">
                                    <span class="badge text-bg-warning ms-1" title="Alergias">
                                        <i class="bi bi-exclamation-triangle"></i> <c:out value="${c.paciente.alergias}"/></span>
                                </c:if>
                            </td>
                            <c:if test="${not u.odontologo}"><td><c:out value="${c.odontologo.nombreCompleto}"/></td></c:if>
                            <td class="text-secondary"><c:out value="${c.motivo}"/></td>
                            <td><span class="badge estado-${c.estado}">${c.estado.texto}</span></td>
                            <%-- El odontólogo atiende desde aquí, sin pasar por la agenda (RN04: desde que empieza la cita) --%>
                            <c:if test="${u.odontologo}">
                                <td class="text-end text-nowrap">
                                    <c:if test="${c.puedeAtender(ahora)}">
                                        <a class="btn btn-sm btn-odonto" href="${pageContext.request.contextPath}/atenciones?accion=registrar&amp;cita=${c.id}">
                                            <i class="bi bi-clipboard2-pulse" aria-hidden="true"></i> Atender</a>
                                    </c:if>
                                    <c:if test="${c.estado == 'ATENDIDA'}">
                                        <a class="btn btn-sm btn-outline-success" href="${pageContext.request.contextPath}/atenciones?accion=ver&amp;cita=${c.id}">
                                            <i class="bi bi-clipboard2-check" aria-hidden="true"></i> Ver atención</a>
                                    </c:if>
                                </td>
                            </c:if>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
