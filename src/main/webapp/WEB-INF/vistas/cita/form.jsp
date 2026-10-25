<c:set var="titulo" value="${empty cita ? 'Nueva cita' : 'Reprogramar cita'}"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<nav aria-label="Ruta de navegación">
    <ol class="breadcrumb small">
        <li class="breadcrumb-item"><a href="${ctx}/citas?fecha=${empty cita ? f.v.fecha : cita.fecha}">Agenda</a></li>
        <li class="breadcrumb-item active" aria-current="page">${titulo}</li>
    </ol>
</nav>
<h1 class="h3 mb-3">${titulo}</h1>

<c:if test="${not empty errores}">
    <div class="alert alert-danger" role="alert">
        <i class="bi bi-exclamation-circle" aria-hidden="true"></i> No se guardó: revisa los datos marcados en rojo.
    </div>
</c:if>

<div class="row g-3">
    <div class="col-lg-7">
        <div class="card border-0 shadow-sm">
            <div class="card-body">
                <%-- Sin accion oculta: la elige el botón que se pulse (Guardar o Ver disponibilidad) --%>
                <form method="post" action="${ctx}/citas" id="formCita">
                    <input type="hidden" name="_csrf" value="${csrf}">
                    <input type="hidden" name="id" value="<c:out value='${f.v.id}'/>">
                    <input type="hidden" name="volver" value="${empty cita ? '' : cita.fecha}">

                    <div class="row g-3">
                        <c:choose>
                            <c:when test="${empty cita}">
                                <div class="col-sm-5">
                                    <label for="dni" class="form-label">DNI del paciente <span class="text-danger" aria-hidden="true">*</span></label>
                                    <input type="text" class="form-control font-monospace ${not empty errores.dni ? 'is-invalid' : ''}" id="dni" name="dni"
                                           value="<c:out value='${f.v.dni}'/>" list="listaPacientes" inputmode="numeric" maxlength="8" pattern="[0-9]{8}"
                                           required autocomplete="off" aria-describedby="dni-ayuda${not empty errores.dni ? ' dni-error' : ''}">
                                    <div id="dni-ayuda" class="form-text">Escribe el DNI o elígelo de la lista.</div>
                                    <c:if test="${not empty errores.dni}"><div id="dni-error" class="invalid-feedback">${fn:escapeXml(errores.dni)}</div></c:if>
                                    <datalist id="listaPacientes">
                                        <c:forEach var="p" items="${pacientes}">
                                            <option value="${p.dni}"><c:out value="${p.apellidos}, ${p.nombres}"/></option>
                                        </c:forEach>
                                    </datalist>
                                </div>
                                <div class="col-sm-7">
                                    <label for="odontologo" class="form-label">Odontólogo <span class="text-danger" aria-hidden="true">*</span></label>
                                    <select class="form-select ${not empty errores.odontologo ? 'is-invalid' : ''}" id="odontologo" name="odontologo" required
                                            ${not empty errores.odontologo ? 'aria-describedby="odontologo-error"' : ''}>
                                        <option value="">Elige…</option>
                                        <c:forEach var="o" items="${odontologos}">
                                            <option value="${o.id}" ${f.v.odontologo == o.id.toString() ? 'selected' : ''}>
                                                <c:out value="${o.nombreCompleto} · ${o.especialidad.nombre}"/></option>
                                        </c:forEach>
                                    </select>
                                    <c:if test="${not empty errores.odontologo}"><div id="odontologo-error" class="invalid-feedback">${fn:escapeXml(errores.odontologo)}</div></c:if>
                                </div>
                            </c:when>
                            <c:otherwise>
                                <div class="col-12">
                                    <dl class="row small mb-0 bg-light rounded p-2 mx-0">
                                        <dt class="col-sm-4 fw-normal text-secondary">Paciente</dt>
                                        <dd class="col-sm-8"><c:out value="${cita.paciente.nombreCompleto}"/></dd>
                                        <dt class="col-sm-4 fw-normal text-secondary">Odontólogo</dt>
                                        <dd class="col-sm-8"><c:out value="${cita.odontologo.nombreCompleto}"/></dd>
                                        <dt class="col-sm-4 fw-normal text-secondary">Ahora está para</dt>
                                        <dd class="col-sm-8 mb-0">${cita.fechaTexto}, ${cita.horasTexto}</dd>
                                    </dl>
                                </div>
                            </c:otherwise>
                        </c:choose>

                        <div class="col-sm-5">
                            <label for="fecha" class="form-label">Fecha <span class="text-danger" aria-hidden="true">*</span></label>
                            <input type="date" class="form-control ${not empty errores.fecha ? 'is-invalid' : ''}" id="fecha" name="fecha"
                                   value="<c:out value='${f.v.fecha}'/>" min="${hoyIso}" max="${maxIso}" required
                                   ${not empty errores.fecha ? 'aria-describedby="fecha-error"' : ''}>
                            <c:if test="${not empty errores.fecha}"><div id="fecha-error" class="invalid-feedback">${fn:escapeXml(errores.fecha)}</div></c:if>
                        </div>
                        <div class="col-sm-7 d-flex align-items-end">
                            <button type="submit" name="accion" value="disponibilidad" class="btn btn-outline-secondary" formnovalidate>
                                <i class="bi bi-calendar-week" aria-hidden="true"></i> Ver disponibilidad</button>
                        </div>

                        <div class="col-6 col-sm-5">
                            <label for="inicio" class="form-label">Hora <span class="text-danger" aria-hidden="true">*</span></label>
                            <input type="time" class="form-control ${not empty errores.inicio ? 'is-invalid' : ''}" id="inicio" name="inicio"
                                   value="<c:out value='${f.v.inicio}'/>" min="06:00" max="22:00" step="900" required
                                   aria-describedby="inicio-ayuda${not empty errores.inicio ? ' inicio-error' : ''}">
                            <div id="inicio-ayuda" class="form-text">En cuartos de hora.</div>
                            <c:if test="${not empty errores.inicio}"><div id="inicio-error" class="invalid-feedback">${fn:escapeXml(errores.inicio)}</div></c:if>
                        </div>
                        <div class="col-6 col-sm-4">
                            <label for="duracion" class="form-label">Duración <span class="text-danger" aria-hidden="true">*</span></label>
                            <select class="form-select ${not empty errores.duracion ? 'is-invalid' : ''}" id="duracion" name="duracion" required
                                    ${not empty errores.duracion ? 'aria-describedby="duracion-error"' : ''}>
                                <option value="">Elige…</option>
                                <c:forEach var="d" items="${duraciones}">
                                    <option value="${d}" ${f.v.duracion == d.toString() ? 'selected' : ''}>${d} min</option>
                                </c:forEach>
                            </select>
                            <c:if test="${not empty errores.duracion}"><div id="duracion-error" class="invalid-feedback">${fn:escapeXml(errores.duracion)}</div></c:if>
                        </div>

                        <div class="col-12">
                            <label for="motivo" class="form-label">Motivo</label>
                            <input type="text" class="form-control ${not empty errores.motivo ? 'is-invalid' : ''}" id="motivo" name="motivo"
                                   value="<c:out value='${f.v.motivo}'/>" maxlength="200" placeholder="Por ejemplo: dolor en muela inferior"
                                   ${not empty errores.motivo ? 'aria-describedby="motivo-error"' : ''}>
                            <c:if test="${not empty errores.motivo}"><div id="motivo-error" class="invalid-feedback">${fn:escapeXml(errores.motivo)}</div></c:if>
                        </div>
                    </div>

                    <div class="d-flex gap-2 mt-4">
                        <button type="submit" name="accion" value="guardar" class="btn btn-odonto">
                            <i class="bi bi-check-lg" aria-hidden="true"></i> ${empty cita ? 'Agendar' : 'Guardar cambio'}</button>
                        <a class="btn btn-outline-secondary" href="${ctx}/citas?fecha=${empty cita ? f.v.fecha : cita.fecha}">Volver</a>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <%-- Disponibilidad del odontólogo ese día: ayuda a elegir una hora libre antes de guardar --%>
    <div class="col-lg-5">
        <section class="card border-0 shadow-sm" aria-labelledby="titulo-disponibilidad">
            <div class="card-body">
                <h2 class="h6 mb-2" id="titulo-disponibilidad"><i class="bi bi-calendar-week" aria-hidden="true"></i> Disponibilidad</h2>
                <c:choose>
                    <c:when test="${empty fechaElegida}">
                        <p class="small text-secondary mb-0">Elige el odontólogo y la fecha, y pulsa <strong>Ver disponibilidad</strong>
                            para ver su horario y las horas ocupadas.</p>
                    </c:when>
                    <c:otherwise>
                        <p class="small mb-2">${fechaElegida}</p>
                        <c:choose>
                            <c:when test="${empty horarioDia}">
                                <p class="small text-danger mb-0"><i class="bi bi-slash-circle" aria-hidden="true"></i> No atiende este día.</p>
                            </c:when>
                            <c:otherwise>
                                <p class="small mb-2"><span class="text-secondary">Horario:</span> <strong>${horarioDia}</strong></p>
                                <c:choose>
                                    <c:when test="${empty ocupadas}">
                                        <p class="small text-success mb-0"><i class="bi bi-check-circle" aria-hidden="true"></i> Sin citas: todo el horario está libre.</p>
                                    </c:when>
                                    <c:otherwise>
                                        <p class="small text-secondary mb-1">Horas ocupadas:</p>
                                        <ul class="list-group list-group-flush small">
                                            <c:forEach var="o" items="${ocupadas}">
                                                <li class="list-group-item px-0 d-flex justify-content-between gap-2">
                                                    <span><strong>${o.horasTexto}</strong>&nbsp;<c:out value="${o.paciente.nombreCompleto}"/></span>
                                                    <c:choose>
                                                        <c:when test="${not empty cita and o.id == cita.id}"><span class="badge text-bg-light border">Esta cita</span></c:when>
                                                        <c:otherwise><span class="badge estado-${o.estado}">${o.estado.texto}</span></c:otherwise>
                                                    </c:choose>
                                                </li>
                                            </c:forEach>
                                        </ul>
                                    </c:otherwise>
                                </c:choose>
                            </c:otherwise>
                        </c:choose>
                    </c:otherwise>
                </c:choose>
            </div>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
