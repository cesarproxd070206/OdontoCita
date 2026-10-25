<c:set var="titulo" value="Horarios"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="seccion" value="odontologos"/>
<%@ include file="/WEB-INF/plantilla/admin-nav.jspf" %>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/admin/odontologos">Odontólogos</a></li>
        <li class="breadcrumb-item active" aria-current="page">Horarios</li>
    </ol>
</nav>
<h2 class="h5 mb-3">Horarios de <c:out value="${odontologo.nombreCompleto}"/></h2>

<div class="row g-3">
    <div class="col-lg-7">
        <div class="card border-0 shadow-sm">
            <c:choose>
                <c:when test="${empty horarios}">
                    <div class="card-body text-secondary" role="status">Todavía no tiene horarios. Agrega el primero.</div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table align-middle mb-0">
                            <thead class="table-light">
                            <tr><th scope="col">Día</th><th scope="col">Desde</th><th scope="col">Hasta</th><th scope="col">Estado</th><th scope="col"><span class="visually-hidden">Acciones</span></th></tr>
                            </thead>
                            <tbody>
                            <c:forEach var="h" items="${horarios}">
                                <tr class="${h.activo ? '' : 'text-secondary'}">
                                    <td>${h.diaNombre}</td>
                                    <td>${h.horaInicio}</td>
                                    <td>${h.horaFin}</td>
                                    <td><c:set var="activo" value="${h.activo}"/><%@ include file="/WEB-INF/plantilla/estado.jspf" %></td>
                                    <td class="text-end">
                                        <c:set var="accionUrl" value="${ctx}/admin/horarios"/><c:set var="idRegistro" value="${h.id}"/>
                                        <c:set var="extraNombre" value="odontologo"/><c:set var="extraValor" value="${odontologo.id}"/>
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
    </div>

    <div class="col-lg-5">
        <div class="card border-0 shadow-sm">
            <div class="card-body">
                <h3 class="h6 mb-3">Agregar horario</h3>
                <form method="post" action="${ctx}/admin/horarios">
                    <input type="hidden" name="_csrf" value="${csrf}">
                    <input type="hidden" name="accion" value="agregar">
                    <input type="hidden" name="odontologo" value="${odontologo.id}">
                    <div class="row g-2">
                        <div class="col-12">
                            <label for="dia" class="form-label">Día</label>
                            <select class="form-select ${not empty errores.dia ? 'is-invalid' : ''}" id="dia" name="dia" required>
                                <option value="">Elige…</option>
                                <c:forEach var="d" items="${['Lunes','Martes','Miércoles','Jueves','Viernes','Sábado','Domingo']}" varStatus="i">
                                    <option value="${i.count}" ${f.v.dia == i.count.toString() ? 'selected' : ''}>${d}</option>
                                </c:forEach>
                            </select>
                            <c:if test="${not empty errores.dia}"><div class="invalid-feedback">${errores.dia}</div></c:if>
                        </div>
                        <div class="col-6">
                            <label for="inicio" class="form-label">Desde</label>
                            <input type="time" class="form-control ${not empty errores.inicio ? 'is-invalid' : ''}" id="inicio" name="inicio"
                                   value="<c:out value='${f.v.inicio}'/>" min="06:00" max="22:00" step="900" required
                                   ${not empty errores.inicio ? 'aria-describedby="inicio-error"' : ''}>
                            <c:if test="${not empty errores.inicio}"><div id="inicio-error" class="invalid-feedback">${errores.inicio}</div></c:if>
                        </div>
                        <div class="col-6">
                            <label for="fin" class="form-label">Hasta</label>
                            <input type="time" class="form-control ${not empty errores.fin ? 'is-invalid' : ''}" id="fin" name="fin"
                                   value="<c:out value='${f.v.fin}'/>" min="06:00" max="22:00" step="900" required
                                   ${not empty errores.fin ? 'aria-describedby="fin-error"' : ''}>
                            <c:if test="${not empty errores.fin}"><div id="fin-error" class="invalid-feedback">${errores.fin}</div></c:if>
                        </div>
                    </div>
                    <button type="submit" class="btn btn-odonto mt-3"><i class="bi bi-plus-lg" aria-hidden="true"></i> Agregar</button>
                </form>
                <p class="small text-secondary mt-3 mb-0">Entre 06:00 y 22:00. Dos horarios del mismo día no pueden cruzarse.</p>
            </div>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
