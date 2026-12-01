<c:set var="u" value="${sessionScope.usuario}"/>
<c:set var="titulo" value="${u.odontologo ? 'Mis planes de tratamiento' : 'Planes de tratamiento'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="h3 mb-1">${titulo}</h1>
<p class="small text-secondary mb-3">
    <c:choose>
        <c:when test="${u.odontologo}">Para armar un plan, abre la ficha del paciente y elige «Nuevo plan».</c:when>
        <c:when test="${u.recepcion}">Aquí se cobran las cuotas, siempre en orden. Las atenciones del plan no se cobran aparte.</c:when>
        <c:otherwise>Presupuestos de los odontólogos que el paciente paga en cuotas.</c:otherwise>
    </c:choose>
</p>

<%-- Filtro por estado: enlaces (GET), la URL se puede guardar --%>
<ul class="nav nav-pills mb-3" aria-label="Filtrar por estado del plan">
    <c:forEach var="op" items="${['vigentes', 'pagados', 'anulados', 'todos']}">
        <li class="nav-item">
            <a class="nav-link ${estado == op ? 'active' : ''}" href="${ctx}/planes?estado=${op}"
               ${estado == op ? 'aria-current="page"' : ''}>${op == 'vigentes' ? 'Vigentes' : op == 'pagados' ? 'Pagados' : op == 'anulados' ? 'Anulados' : 'Todos'}</a>
        </li>
    </c:forEach>
</ul>

<div class="card border-0 shadow-sm">
    <c:choose>
        <c:when test="${pagina.total == 0}">
            <div class="card-body text-center py-5" role="status">
                <i class="bi bi-journal-x fs-1 text-secondary" aria-hidden="true"></i>
                <p class="mt-2 mb-0 text-secondary">No hay planes ${estado == 'vigentes' ? 'vigentes' : estado == 'pagados' ? 'pagados' : estado == 'anulados' ? 'anulados' : 'registrados'}.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <caption class="visually-hidden">${titulo}, los más recientes primero</caption>
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Plan</th>
                        <th scope="col">Paciente</th>
                        <c:if test="${not u.odontologo}"><th scope="col">Odontólogo</th></c:if>
                        <th scope="col" class="text-end">Total</th>
                        <th scope="col" class="text-end">Saldo</th>
                        <th scope="col">Cuotas</th>
                        <th scope="col">Estado</th>
                        <th scope="col"><span class="visually-hidden">Acciones</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${pagina.elementos}">
                        <c:set var="siguiente" value="${p.siguienteCuota}"/>
                        <tr>
                            <td class="text-nowrap">${p.numeroTexto}<div class="small text-secondary">${p.creadoEnTexto}</div></td>
                            <td><c:out value="${p.paciente.nombreCompleto}"/></td>
                            <c:if test="${not u.odontologo}"><td><c:out value="${p.odontologo.nombreCompleto}"/></td></c:if>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${p.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${p.saldo}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="text-nowrap">
                                ${p.cuotasPagadas} de ${p.numeroCuotas} pagadas
                                <c:if test="${p.vigente and not empty siguiente}">
                                    <div class="small ${siguiente.isVencidaEl(hoy) ? 'text-danger fw-semibold' : 'text-secondary'}">
                                        <c:if test="${siguiente.isVencidaEl(hoy)}"><i class="bi bi-exclamation-circle" aria-hidden="true"></i> Vencida: </c:if>
                                        cuota ${siguiente.numero} vence ${siguiente.venceTexto}</div>
                                </c:if>
                            </td>
                            <td><%@ include file="/WEB-INF/plantilla/estado-plan.jspf" %></td>
                            <td class="text-end text-nowrap">
                                <c:if test="${u.recepcion and p.vigente}">
                                    <a class="btn btn-sm btn-odonto" href="${ctx}/planes?accion=cobrar&amp;id=${p.id}"><i class="bi bi-cash-coin" aria-hidden="true"></i> Cobrar cuota
                                        <span class="visually-hidden">del plan de <c:out value="${p.paciente.nombreCompleto}"/></span></a>
                                </c:if>
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/planes?accion=ver&amp;id=${p.id}">Ver
                                    <span class="visually-hidden">el plan de <c:out value="${p.paciente.nombreCompleto}"/></span></a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<c:if test="${pagina.total > 0}">
    <p class="small text-secondary mt-2 mb-0">Mostrando ${pagina.desde}–${pagina.hasta} de ${pagina.total}</p>
</c:if>
<c:url var="urlPaginas" value="/planes"><c:param name="estado" value="${estado}"/><c:param name="pagina" value=""/></c:url>
<%@ include file="/WEB-INF/plantilla/paginacion.jspf" %>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
