<c:set var="titulo" value="Odontólogos"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="odontologos"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h2 class="h5 mb-0">Odontólogos</h2>
    <a class="btn btn-odonto" href="${ctx}/admin/odontologos?accion=nuevo"><i class="bi bi-person-plus" aria-hidden="true"></i> Nuevo odontólogo</a>
</div>

<div class="card border-0 shadow-sm">
    <c:choose>
        <c:when test="${empty odontologos}">
            <div class="card-body text-secondary" role="status">Todavía no hay odontólogos.</div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                    <tr>
                        <th scope="col">Odontólogo</th><th scope="col">Colegiatura</th><th scope="col">Especialidad</th>
                        <th scope="col">Usuario</th><th scope="col">Estado</th><th scope="col"><span class="visually-hidden">Acciones</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="o" items="${odontologos}">
                        <tr>
                            <td><c:out value="${o.apellidos}, ${o.nombres}"/></td>
                            <td class="font-monospace"><c:out value="${o.cop}"/></td>
                            <td><c:out value="${o.especialidad.nombre}"/></td>
                            <td class="font-monospace small"><c:out value="${o.usuario.username}"/></td>
                            <td><c:set var="activo" value="${o.activo}"/><%@ include file="/WEB-INF/plantilla/estado.jspf" %></td>
                            <td class="text-end text-nowrap">
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/admin/horarios?odontologo=${o.id}"><i class="bi bi-clock" aria-hidden="true"></i> Horarios</a>
                                <a class="btn btn-sm btn-outline-secondary" href="${ctx}/admin/odontologos?accion=editar&amp;id=${o.id}">Editar</a>
                                <c:set var="accionUrl" value="${ctx}/admin/odontologos"/><c:set var="idRegistro" value="${o.id}"/>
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
