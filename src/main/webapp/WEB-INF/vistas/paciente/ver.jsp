<c:set var="titulo" value="${paciente.nombreCompleto}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="u" value="${sessionScope.usuario}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/pacientes">Pacientes</a></li>
        <li class="breadcrumb-item active" aria-current="page"><c:out value="${paciente.nombreCompleto}"/></li>
    </ol>
</nav>

<div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-3">
    <div>
        <h1 class="h3 mb-1"><c:out value="${paciente.nombreCompleto}"/></h1>
        <c:choose>
            <c:when test="${paciente.activo}"><span class="badge text-bg-success"><i class="bi bi-check-circle" aria-hidden="true"></i> Activo</span></c:when>
            <c:otherwise><span class="badge text-bg-secondary"><i class="bi bi-slash-circle" aria-hidden="true"></i> Inactivo</span></c:otherwise>
        </c:choose>
    </div>
    <c:if test="${puedeEditar}">
        <div class="d-flex flex-wrap gap-2">
            <c:if test="${paciente.activo}">
                <a class="btn btn-odonto" href="${ctx}/citas?accion=nueva&amp;paciente=${paciente.id}"><i class="bi bi-calendar-plus" aria-hidden="true"></i> Agendar cita</a>
            </c:if>
            <a class="btn btn-outline-secondary" href="${ctx}/pacientes?accion=editar&amp;id=${paciente.id}"><i class="bi bi-pencil" aria-hidden="true"></i> Editar</a>
            <form method="post" action="${ctx}/pacientes" class="m-0"
                  onsubmit="return confirm('${paciente.activo ? '¿Desactivar a este paciente? No podrá recibir nuevas citas.' : '¿Volver a activar a este paciente?'}');">
                <input type="hidden" name="_csrf" value="${csrf}">
                <input type="hidden" name="id" value="${paciente.id}">
                <c:choose>
                    <c:when test="${paciente.activo}">
                        <input type="hidden" name="accion" value="desactivar">
                        <button type="submit" class="btn btn-outline-danger"><i class="bi bi-person-dash" aria-hidden="true"></i> Desactivar</button>
                    </c:when>
                    <c:otherwise>
                        <input type="hidden" name="accion" value="activar">
                        <button type="submit" class="btn btn-outline-success"><i class="bi bi-person-check" aria-hidden="true"></i> Activar</button>
                    </c:otherwise>
                </c:choose>
            </form>
        </div>
    </c:if>
</div>

<c:if test="${not empty paciente.alergias}">
    <div class="alert alert-warning d-flex gap-2" role="note">
        <i class="bi bi-exclamation-triangle-fill" aria-hidden="true"></i>
        <div><strong>Alergias:</strong> <c:out value="${paciente.alergias}"/></div>
    </div>
</c:if>

<div class="row g-3">
    <div class="col-lg-4">
        <div class="card border-0 shadow-sm h-100">
            <div class="card-body">
                <h2 class="h6 text-secondary mb-3">Datos del paciente</h2>
                <dl class="row mb-0 small">
                    <dt class="col-5 fw-normal text-secondary">DNI</dt>
                    <dd class="col-7 font-monospace">${paciente.dni}</dd>
                    <dt class="col-5 fw-normal text-secondary">Nacimiento</dt>
                    <dd class="col-7">
                        <c:choose>
                            <c:when test="${empty paciente.fechaNacimiento}">—</c:when>
                            <c:otherwise>${paciente.fechaNacimientoTexto} (${paciente.edad} años)</c:otherwise>
                        </c:choose>
                    </dd>
                    <dt class="col-5 fw-normal text-secondary">Celular</dt>
                    <dd class="col-7"><c:out value="${empty paciente.telefono ? '—' : paciente.telefono}"/></dd>
                    <dt class="col-5 fw-normal text-secondary">Correo</dt>
                    <dd class="col-7 text-break mb-0"><c:out value="${empty paciente.correo ? '—' : paciente.correo}"/></dd>
                </dl>
            </div>
        </div>
    </div>

    <div class="col-lg-8">
        <div class="card border-0 shadow-sm h-100">
            <div class="card-body pb-0">
                <h2 class="h6 text-secondary mb-1">Historial de citas</h2>
                <c:if test="${u.odontologo}"><p class="small text-secondary mb-0">Solo se muestran las citas contigo.</p></c:if>
            </div>
            <c:choose>
                <c:when test="${empty citas}">
                    <div class="card-body text-secondary small" role="status">Este paciente todavía no tiene citas.</div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-sm align-middle mb-0 mt-2">
                            <thead class="table-light">
                            <tr>
                                <th scope="col">Fecha</th>
                                <th scope="col">Hora</th>
                                <c:if test="${not u.odontologo}"><th scope="col">Odontólogo</th></c:if>
                                <th scope="col">Motivo</th>
                                <th scope="col">Estado</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="c" items="${citas}">
                                <tr>
                                    <td class="text-nowrap">${c.fechaTexto}</td>
                                    <td class="text-nowrap">${c.horaInicio}</td>
                                    <c:if test="${not u.odontologo}"><td><c:out value="${c.odontologo.nombreCompleto}"/></td></c:if>
                                    <td class="text-secondary"><c:out value="${c.motivo}"/></td>
                                    <td><span class="badge estado-${c.estado}">${c.estado.texto}</span></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<%-- Planes de tratamiento (maestro con tratamientos y cuotas) --%>
<section class="card border-0 shadow-sm mt-3" aria-labelledby="titulo-planes">
    <div class="card-body pb-0 d-flex flex-wrap justify-content-between align-items-start gap-2">
        <div>
            <h2 class="h6 text-secondary mb-1" id="titulo-planes">Planes de tratamiento</h2>
            <c:if test="${u.odontologo}"><p class="small text-secondary mb-0">Solo se muestran tus planes.</p></c:if>
        </div>
        <c:if test="${puedeCrearPlan and paciente.activo}">
            <a class="btn btn-sm btn-odonto" href="${ctx}/planes?accion=nuevo&amp;paciente=${paciente.id}"><i class="bi bi-journal-plus" aria-hidden="true"></i> Nuevo plan</a>
        </c:if>
    </div>
    <c:choose>
        <c:when test="${empty planes}">
            <div class="card-body text-secondary small" role="status">Este paciente no tiene planes de tratamiento.</div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-sm align-middle mb-0 mt-2">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Plan</th>
                        <c:if test="${not u.odontologo}"><th scope="col">Odontólogo</th></c:if>
                        <th scope="col" class="text-end">Total</th>
                        <th scope="col" class="text-end">Saldo</th>
                        <th scope="col">Cuotas</th>
                        <th scope="col">Estado</th>
                        <th scope="col"><span class="visually-hidden">Acciones</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${planes}">
                        <tr>
                            <td class="text-nowrap">${p.numeroTexto} · ${p.creadoEnTexto}</td>
                            <c:if test="${not u.odontologo}"><td><c:out value="${p.odontologo.nombreCompleto}"/></td></c:if>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${p.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${p.saldo}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="text-nowrap">${p.cuotasPagadas} de ${p.numeroCuotas}
                                <c:if test="${p.tieneCuotaVencidaEl(hoy)}"><span class="badge text-bg-danger ms-1">Cuota vencida</span></c:if></td>
                            <td><%@ include file="/WEB-INF/plantilla/estado-plan.jspf" %></td>
                            <td class="text-end"><a class="btn btn-sm btn-outline-secondary" href="${ctx}/planes?accion=ver&amp;id=${p.id}">Ver
                                <span class="visually-hidden">el plan ${p.numeroTexto}</span></a></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
