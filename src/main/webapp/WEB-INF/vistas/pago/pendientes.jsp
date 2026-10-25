<c:set var="titulo" value="Cobros"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <h1 class="h3 mb-0">Atenciones por cobrar</h1>
    <a class="small" href="${ctx}/atenciones?estado=pagadas">Ver las ya pagadas <i class="bi bi-arrow-right" aria-hidden="true"></i></a>
</div>

<div class="card border-0 shadow-sm">
    <c:choose>
        <c:when test="${pagina.total == 0}">
            <div class="card-body text-center py-5" role="status">
                <i class="bi bi-check2-circle fs-1 text-success" aria-hidden="true"></i>
                <p class="mt-2 mb-0 text-secondary">No hay atenciones por cobrar.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <caption class="visually-hidden">Atenciones pendientes de cobro, las más recientes primero</caption>
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Atendido</th>
                        <th scope="col">Paciente</th>
                        <th scope="col">Odontólogo</th>
                        <th scope="col" class="text-end">Total</th>
                        <th scope="col"><span class="visually-hidden">Acciones</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="a" items="${pagina.elementos}">
                        <tr>
                            <td class="text-nowrap">${a.fechaHoraTexto}</td>
                            <td><c:out value="${a.cita.paciente.nombreCompleto}"/></td>
                            <td><c:out value="${a.cita.odontologo.nombreCompleto}"/></td>
                            <td class="text-end text-nowrap fw-semibold">S/ <fmt:formatNumber value="${a.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="text-end text-nowrap">
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/atenciones?accion=ver&amp;id=${a.id}">Ver
                                    <span class="visually-hidden">la atención de <c:out value="${a.cita.paciente.nombreCompleto}"/></span></a>
                                <c:if test="${puedeCobrar}">
                                    <a class="btn btn-sm btn-odonto" href="${ctx}/pagos?accion=cobrar&amp;atencion=${a.id}">
                                        <i class="bi bi-cash-coin" aria-hidden="true"></i> Cobrar
                                        <span class="visually-hidden">a <c:out value="${a.cita.paciente.nombreCompleto}"/></span></a>
                                </c:if>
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
                <a class="page-link" href="${ctx}/pagos?pagina=${pagina.numero - 1}">Anterior</a></li>
            <c:forEach var="n" begin="1" end="${pagina.totalPaginas}">
                <li class="page-item ${n == pagina.numero ? 'active' : ''}">
                    <a class="page-link" href="${ctx}/pagos?pagina=${n}" ${n == pagina.numero ? 'aria-current="page"' : ''}>${n}</a></li>
            </c:forEach>
            <li class="page-item ${pagina.haySiguiente ? '' : 'disabled'}">
                <a class="page-link" href="${ctx}/pagos?pagina=${pagina.numero + 1}">Siguiente</a></li>
        </ul>
    </nav>
</c:if>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
