<c:set var="titulo" value="Reportes"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="h3 mb-1">Reportes</h1>
<p class="text-secondary mb-4">Cada reporte se abre como PDF en otra pestaña, listo para imprimir o guardar.</p>

<div class="row g-3">
    <%-- RF14: agenda del día (admin y recepción). Es una consulta: va por GET --%>
    <div class="col-md-6">
        <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-agenda">
            <div class="card-body">
                <h2 class="h5" id="titulo-agenda"><i class="bi bi-calendar-week text-odonto" aria-hidden="true"></i> Agenda del día</h2>
                <p class="small text-secondary">Las citas de un día agrupadas por odontólogo, con su estado. Sin datos clínicos.</p>
                <form method="get" action="${ctx}/reportes" target="_blank">
                    <input type="hidden" name="accion" value="agenda">
                    <div class="mb-3">
                        <label for="fecha" class="form-label">Fecha</label>
                        <input type="date" class="form-control" id="fecha" name="fecha" value="${hoyIso}" required>
                    </div>
                    <div class="mb-3">
                        <label for="odontologo" class="form-label">Odontólogo</label>
                        <select class="form-select" id="odontologo" name="odontologo">
                            <option value="">Todos</option>
                            <c:forEach var="o" items="${odontologos}">
                                <option value="${o.id}"><c:out value="${o.nombreCompleto}"/>${o.activo ? '' : ' (inactivo)'}</option>
                            </c:forEach>
                        </select>
                    </div>
                    <button type="submit" class="btn btn-odonto"><i class="bi bi-file-earmark-pdf" aria-hidden="true"></i> Ver PDF
                        <span class="visually-hidden">(se abre en otra pestaña)</span></button>
                </form>
            </div>
        </section>
    </div>

    <%-- RF15: ingresos del mes, solo para el administrador --%>
    <c:if test="${puedeVerIngresos}">
        <div class="col-md-6">
            <section class="card border-0 shadow-sm h-100" aria-labelledby="titulo-ingresos">
                <div class="card-body">
                    <h2 class="h5" id="titulo-ingresos"><i class="bi bi-graph-up text-odonto" aria-hidden="true"></i> Ingresos del mes</h2>
                    <p class="small text-secondary">Lo cobrado en el mes por tratamiento y por medio de pago. Cuenta los cobros por su
                        fecha de pago; lo que está por cobrar no entra.</p>
                    <form method="get" action="${ctx}/reportes" target="_blank">
                        <input type="hidden" name="accion" value="ingresos">
                        <div class="mb-3">
                            <label for="mes" class="form-label">Mes</label>
                            <input type="month" class="form-control" id="mes" name="mes" value="${mesIso}" max="${mesIso}"
                                   pattern="[0-9]{4}-[0-9]{2}" required aria-describedby="mes-ayuda">
                            <div id="mes-ayuda" class="form-text">Si tu navegador no muestra el calendario, escríbelo así: ${mesIso}.</div>
                        </div>
                        <button type="submit" class="btn btn-odonto"><i class="bi bi-file-earmark-pdf" aria-hidden="true"></i> Ver PDF
                            <span class="visually-hidden">(se abre en otra pestaña)</span></button>
                    </form>
                </div>
            </section>
        </div>
    </c:if>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
