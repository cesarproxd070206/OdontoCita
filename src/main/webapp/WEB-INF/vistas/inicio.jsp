<c:set var="titulo" value="Inicio"/>
<%@ include file="/WEB-INF/plantilla/cabecera.jspf" %>

<h1 class="h3 mb-4">Panel de inicio</h1>

<div class="row g-3">
    <div class="col-md-4">
        <div class="card tarjeta-cifra border-0 shadow-sm">
            <div class="card-body d-flex align-items-center gap-3">
                <div class="icono"><i class="bi bi-people"></i></div>
                <div>
                    <div class="text-secondary small">Pacientes activos</div>
                    <div class="fs-3 fw-semibold">${pacientes}</div>
                </div>
            </div>
        </div>
    </div>
    <div class="col-md-4">
        <div class="card tarjeta-cifra border-0 shadow-sm">
            <div class="card-body d-flex align-items-center gap-3">
                <div class="icono"><i class="bi bi-calendar-check"></i></div>
                <div>
                    <div class="text-secondary small">Citas programadas hoy</div>
                    <div class="fs-3 fw-semibold">${citasHoy}</div>
                </div>
            </div>
        </div>
    </div>
    <div class="col-md-4">
        <div class="card tarjeta-cifra border-0 shadow-sm">
            <div class="card-body d-flex align-items-center gap-3">
                <div class="icono"><i class="bi bi-cash-coin"></i></div>
                <div>
                    <div class="text-secondary small">Atenciones por cobrar</div>
                    <div class="fs-3 fw-semibold">${porCobrar}</div>
                </div>
            </div>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/plantilla/pie.jspf" %>
