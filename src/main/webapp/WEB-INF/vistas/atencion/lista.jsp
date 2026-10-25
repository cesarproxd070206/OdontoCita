<c:set var="u" value="${sessionScope.usuario}"/>
<c:set var="titulo" value="${u.odontologo ? 'Mis atenciones' : 'Atenciones'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="h3 mb-3">${titulo}</h1>

<%-- Filtro por estado de cobro: enlaces (GET), la URL se puede guardar --%>
<ul class="nav nav-pills mb-3" aria-label="Filtrar por estado de cobro">
    <c:forEach var="op" items="${['todas', 'pendientes', 'pagadas']}">
        <li class="nav-item">
            <a class="nav-link ${estado == op ? 'active' : ''}" href="${ctx}/atenciones?estado=${op}"
               ${estado == op ? 'aria-current="page"' : ''}>${op == 'todas' ? 'Todas' : op == 'pendientes' ? 'Por cobrar' : 'Pagadas'}</a>
        </li>
    </c:forEach>
</ul>

<div class="card border-0 shadow-sm">
    <c:choose>
        <c:when test="${pagina.total == 0}">
            <div class="card-body text-center py-5" role="status">
                <i class="bi bi-clipboard2-x fs-1 text-secondary" aria-hidden="true"></i>
                <p class="mt-2 mb-0 text-secondary">No hay atenciones ${estado == 'pendientes' ? 'por cobrar' : estado == 'pagadas' ? 'pagadas' : 'registradas'}.</p>
                <c:if test="${u.odontologo}"><p class="small text-secondary mb-0">Se registran desde tu agenda, con el botón «Atender» de cada cita.</p></c:if>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <caption class="visually-hidden">${titulo}, las más recientes primero</caption>
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Fecha</th>
                        <th scope="col">Paciente</th>
                        <c:if test="${not u.odontologo}"><th scope="col">Odontólogo</th></c:if>
                        <th scope="col" class="text-end">Total</th>
                        <th scope="col">Cobro</th>
                        <th scope="col"><span class="visually-hidden">Acciones</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="a" items="${pagina.elementos}">
                        <tr>
                            <td class="text-nowrap">${a.fechaHoraTexto}</td>
                            <td><c:out value="${a.cita.paciente.nombreCompleto}"/></td>
                            <c:if test="${not u.odontologo}"><td><c:out value="${a.cita.odontologo.nombreCompleto}"/></td></c:if>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${a.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td><%@ include file="/WEB-INF/plantilla/estado-pago.jspf" %></td>
                            <td class="text-end">
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/atenciones?accion=ver&amp;id=${a.id}">Ver
                                    <span class="visually-hidden">la atención de <c:out value="${a.cita.paciente.nombreCompleto}"/></span></a>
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
<c:if test="${pagina.totalPaginas > 1}">
    <nav aria-label="Páginas" class="mt-2">
        <ul class="pagination pagination-sm">
            <li class="page-item ${pagina.hayAnterior ? '' : 'disabled'}">
                <a class="page-link" href="${ctx}/atenciones?estado=${estado}&amp;pagina=${pagina.numero - 1}">Anterior</a></li>
            <c:forEach var="n" begin="1" end="${pagina.totalPaginas}">
                <li class="page-item ${n == pagina.numero ? 'active' : ''}">
                    <a class="page-link" href="${ctx}/atenciones?estado=${estado}&amp;pagina=${n}" ${n == pagina.numero ? 'aria-current="page"' : ''}>${n}</a></li>
            </c:forEach>
            <li class="page-item ${pagina.haySiguiente ? '' : 'disabled'}">
                <a class="page-link" href="${ctx}/atenciones?estado=${estado}&amp;pagina=${pagina.numero + 1}">Siguiente</a></li>
        </ul>
    </nav>
</c:if>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
