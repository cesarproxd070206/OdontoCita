<c:set var="titulo" value="Pacientes"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <h1 class="h3 mb-0">Pacientes</h1>
    <c:if test="${puedeEditar}">
        <a class="btn btn-odonto" href="${ctx}/pacientes?accion=nuevo"><i class="bi bi-person-plus" aria-hidden="true"></i> Nuevo paciente</a>
    </c:if>
</div>
<c:if test="${sessionScope.usuario.odontologo}">
    <p class="text-secondary small">Se muestran solo los pacientes que tienen citas contigo.</p>
</c:if>

<%-- Búsqueda: los filtros van en la URL, así se pueden recargar o compartir --%>
<form method="get" action="${ctx}/pacientes" class="row g-2 align-items-end mb-3" role="search">
    <div class="col-md-6">
        <label for="q" class="form-label small text-secondary mb-1">Buscar</label>
        <input type="search" class="form-control" id="q" name="q" value="<c:out value='${q}'/>"
               placeholder="Nombre, apellido o DNI" maxlength="80">
    </div>
    <div class="col-sm-6 col-md-3">
        <label for="estado" class="form-label small text-secondary mb-1">Estado</label>
        <select class="form-select" id="estado" name="estado">
            <option value="activos" ${estado == 'activos' ? 'selected' : ''}>Activos</option>
            <option value="inactivos" ${estado == 'inactivos' ? 'selected' : ''}>Inactivos</option>
            <option value="todos" ${estado == 'todos' ? 'selected' : ''}>Todos</option>
        </select>
    </div>
    <div class="col-sm-6 col-md-3 d-flex gap-2">
        <button type="submit" class="btn btn-outline-secondary flex-grow-1"><i class="bi bi-search" aria-hidden="true"></i> Buscar</button>
        <c:if test="${not empty q or estado != 'activos'}">
            <a class="btn btn-link" href="${ctx}/pacientes">Limpiar</a>
        </c:if>
    </div>
</form>

<c:choose>
    <c:when test="${pagina.total == 0}">
        <div class="card border-0 shadow-sm" role="status">
            <div class="card-body text-center py-5">
                <i class="bi bi-person-x display-6 text-secondary" aria-hidden="true"></i>
                <c:choose>
                    <c:when test="${not empty q}">
                        <h2 class="h6 mt-3">No se encontró ningún paciente con «<c:out value="${q}"/>»</h2>
                        <p class="text-secondary small mb-0">Prueba con otra palabra o revisa el filtro de estado.</p>
                    </c:when>
                    <c:otherwise>
                        <h2 class="h6 mt-3">No hay pacientes para mostrar</h2>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </c:when>
    <c:otherwise>
        <p class="text-secondary small mb-2" aria-live="polite">
            Mostrando ${pagina.desde}–${pagina.hasta} de ${pagina.total} paciente${pagina.total == 1 ? '' : 's'}
        </p>
        <div class="card border-0 shadow-sm">
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">DNI</th>
                        <th scope="col">Paciente</th>
                        <th scope="col" class="text-end">Edad</th>
                        <th scope="col">Celular</th>
                        <th scope="col">Estado</th>
                        <th scope="col"><span class="visually-hidden">Acciones</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${pagina.elementos}">
                        <tr>
                            <td class="font-monospace">${p.dni}</td>
                            <td><a href="${ctx}/pacientes?accion=ver&amp;id=${p.id}"><c:out value="${p.apellidos}, ${p.nombres}"/></a></td>
                            <td class="text-end">${empty p.edad ? '—' : p.edad}</td>
                            <td><c:out value="${empty p.telefono ? '—' : p.telefono}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${p.activo}"><span class="badge text-bg-success"><i class="bi bi-check-circle" aria-hidden="true"></i> Activo</span></c:when>
                                    <c:otherwise><span class="badge text-bg-secondary"><i class="bi bi-slash-circle" aria-hidden="true"></i> Inactivo</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="text-end text-nowrap">
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/pacientes?accion=ver&amp;id=${p.id}">Ver</a>
                                <c:if test="${puedeEditar}">
                                    <a class="btn btn-sm btn-outline-secondary" href="${ctx}/pacientes?accion=editar&amp;id=${p.id}">Editar</a>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </div>

        <%-- Paginación: conserva la búsqueda y el estado --%>
        <c:if test="${pagina.totalPaginas > 1}">
            <nav class="mt-3" aria-label="Páginas de pacientes">
                <ul class="pagination justify-content-center mb-0">
                    <li class="page-item ${pagina.hayAnterior ? '' : 'disabled'}">
                        <c:url var="anterior" value="/pacientes"><c:param name="q" value="${q}"/><c:param name="estado" value="${estado}"/><c:param name="pagina" value="${pagina.numero - 1}"/></c:url>
                        <a class="page-link" href="${anterior}" aria-label="Página anterior">&laquo;</a>
                    </li>
                    <c:forEach var="n" begin="1" end="${pagina.totalPaginas}">
                        <c:url var="enlace" value="/pacientes"><c:param name="q" value="${q}"/><c:param name="estado" value="${estado}"/><c:param name="pagina" value="${n}"/></c:url>
                        <li class="page-item ${n == pagina.numero ? 'active' : ''}">
                            <a class="page-link" href="${enlace}" ${n == pagina.numero ? 'aria-current="page"' : ''}>${n}</a>
                        </li>
                    </c:forEach>
                    <li class="page-item ${pagina.haySiguiente ? '' : 'disabled'}">
                        <c:url var="siguiente" value="/pacientes"><c:param name="q" value="${q}"/><c:param name="estado" value="${estado}"/><c:param name="pagina" value="${pagina.numero + 1}"/></c:url>
                        <a class="page-link" href="${siguiente}" aria-label="Página siguiente">&raquo;</a>
                    </li>
                </ul>
            </nav>
        </c:if>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
