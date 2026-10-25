<c:set var="titulo" value="Tratamientos"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="tratamientos"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h2 class="h5 mb-0">Tratamientos y precios</h2>
    <a class="btn btn-odonto" href="${ctx}/admin/tratamientos?accion=nuevo"><i class="bi bi-plus-lg" aria-hidden="true"></i> Nuevo tratamiento</a>
</div>
<p class="small text-secondary">Cambiar un precio no modifica las atenciones ya registradas: cada una guarda el precio del día.</p>

<div class="card border-0 shadow-sm">
    <c:choose>
        <c:when test="${empty tratamientos}">
            <div class="card-body text-secondary" role="status">Todavía no hay tratamientos.</div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                    <tr><th scope="col">Tratamiento</th><th scope="col" class="text-end">Precio</th><th scope="col">Estado</th><th scope="col"><span class="visually-hidden">Acciones</span></th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="t" items="${tratamientos}">
                        <tr>
                            <td>
                                <c:out value="${t.nombre}"/>
                                <c:if test="${not empty t.descripcion}"><div class="small text-secondary"><c:out value="${t.descripcion}"/></div></c:if>
                            </td>
                            <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${t.precio}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td><c:set var="activo" value="${t.activo}"/><%@ include file="/WEB-INF/plantilla/estado.jspf" %></td>
                            <td class="text-end text-nowrap">
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/admin/tratamientos?accion=editar&amp;id=${t.id}">Editar</a>
                                <c:set var="accionUrl" value="${ctx}/admin/tratamientos"/><c:set var="idRegistro" value="${t.id}"/>
                                <%@ include file="/WEB-INF/plantilla/boton-estado.jspf" %>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
