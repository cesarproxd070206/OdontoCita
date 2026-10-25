<c:set var="titulo" value="Especialidades"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="especialidades"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h2 class="h5 mb-0">Especialidades</h2>
    <a class="btn btn-odonto" href="${ctx}/admin/especialidades?accion=nuevo"><i class="bi bi-plus-lg" aria-hidden="true"></i> Nueva especialidad</a>
</div>

<div class="card border-0 shadow-sm">
    <c:choose>
        <c:when test="${empty especialidades}">
            <div class="card-body text-secondary" role="status">Todavía no hay especialidades.</div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                    <tr><th scope="col">Nombre</th><th scope="col">Estado</th><th scope="col"><span class="visually-hidden">Acciones</span></th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="e" items="${especialidades}">
                        <tr>
                            <td><c:out value="${e.nombre}"/></td>
                            <td><c:set var="activo" value="${e.activo}"/><%@ include file="/WEB-INF/plantilla/estado.jspf" %></td>
                            <td class="text-end text-nowrap">
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/admin/especialidades?accion=editar&amp;id=${e.id}">Editar</a>
                                <c:set var="accionUrl" value="${ctx}/admin/especialidades"/><c:set var="idRegistro" value="${e.id}"/>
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
