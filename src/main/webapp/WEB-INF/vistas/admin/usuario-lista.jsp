<c:set var="titulo" value="Usuarios"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="usuarios"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h2 class="h5 mb-0">Cuentas de usuario</h2>
    <a class="btn btn-odonto" href="${ctx}/admin/usuarios?accion=nuevo"><i class="bi bi-person-plus" aria-hidden="true"></i> Nuevo usuario</a>
</div>
<p class="small text-secondary">Las cuentas de odontólogos se crean desde <a href="${ctx}/admin/odontologos">Odontólogos</a>.</p>

<div class="card border-0 shadow-sm">
    <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
            <thead class="table-light">
            <tr>
                <th scope="col">Usuario</th><th scope="col">Rol</th><th scope="col">Nombre</th>
                <th scope="col">Último acceso</th><th scope="col">Estado</th><th scope="col"><span class="visually-hidden">Acciones</span></th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="cu" items="${usuarios}">
                <tr>
                    <td class="font-monospace"><c:out value="${cu.username}"/>
                        <c:if test="${cu.id == sessionScope.usuario.idUsuario}"><span class="badge text-bg-light border ms-1">tú</span></c:if></td>
                    <td><c:out value="${cu.rol.descripcion}"/></td>
                    <td><c:out value="${empty nombres[cu.id] ? '—' : nombres[cu.id]}"/></td>
                    <td class="small text-secondary">${empty cu.ultimoAcceso ? 'Nunca' : fn:replace(cu.ultimoAcceso, 'T', ' ')}</td>
                    <td><c:set var="activo" value="${cu.activo}"/><%@ include file="/WEB-INF/plantilla/estado.jspf" %></td>
                    <td class="text-end text-nowrap">
                        <a class="btn btn-sm btn-outline-secondary" href="${ctx}/admin/usuarios?accion=clave&amp;id=${cu.id}"><i class="bi bi-key" aria-hidden="true"></i> Contraseña</a>
                        <c:if test="${cu.id != sessionScope.usuario.idUsuario}">
                            <c:set var="accionUrl" value="${ctx}/admin/usuarios"/><c:set var="idRegistro" value="${cu.id}"/>
                            <%@ include file="/WEB-INF/plantilla/boton-estado.jspf" %>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
