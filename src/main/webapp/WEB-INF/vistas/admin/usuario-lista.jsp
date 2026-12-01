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
                    <%-- El nombre de un odontólogo viene de su ficha; el de los demás, de su cuenta --%>
                    <td><c:out value="${not empty nombres[cu.id] ? nombres[cu.id] : (empty cu.nombreCompleto ? '—' : cu.nombreCompleto)}"/></td>
                    <td class="small text-secondary">${empty cu.ultimoAcceso ? 'Nunca' : fn:replace(cu.ultimoAcceso, 'T', ' ')}</td>
                    <td><c:set var="activo" value="${cu.activo}"/><%@ include file="/WEB-INF/plantilla/estado.jspf" %>
                        <c:if test="${cu.bloqueadaAhora}">
                            <span class="badge text-bg-warning"><i class="bi bi-lock" aria-hidden="true"></i> Bloqueada</span>
                            <div class="small text-secondary">Restablece su contraseña para desbloquearla.</div>
                        </c:if>
                    </td>
                    <td class="text-end text-nowrap">
                        <c:if test="${empty nombres[cu.id]}">
                            <a class="btn btn-sm btn-outline-secondary" href="${ctx}/admin/usuarios?accion=nombre&amp;id=${cu.id}"><i class="bi bi-pencil" aria-hidden="true"></i> Nombre</a>
                        </c:if>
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

<%-- Tabla rol: solo se lista. Los roles son fijos porque los permisos del sistema dependen de ellos --%>
<section class="mt-4" aria-labelledby="titulo-roles">
    <h2 class="h6 mb-2" id="titulo-roles">Roles del sistema</h2>
    <ul class="list-group list-group-horizontal-md small">
        <c:forEach var="r" items="${roles}">
            <li class="list-group-item flex-fill">
                <span class="badge text-bg-light border font-monospace">${r.codigo}</span>
                <c:out value="${r.descripcion}"/>
            </li>
        </c:forEach>
    </ul>
    <p class="small text-secondary mt-2 mb-0">Los roles son fijos: cada uno tiene sus permisos programados en el sistema.</p>
</section>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
