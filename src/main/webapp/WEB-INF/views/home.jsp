<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>OdontoCita | Gestión odontológica</title>
    <layout:designStyles/>
    <link rel="stylesheet" href="<c:url value='/assets/css/public.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/home.css'/>">
</head>
<body class="public-page">
    <layout:publicHeader showLogin="true"/>
    <main class="public-shell home-main" id="contenido-principal" tabindex="-1">
        <section class="home-hero" aria-labelledby="welcome">
            <div class="home-copy">
                <p class="eyebrow">Gestión odontológica</p>
                <h1 id="welcome">Tu consultorio dental, en un solo lugar.</h1>
                <p class="home-intro">Gestiona las fichas de tus pacientes, organiza las citas y consulta la disponibilidad del equipo desde OdontoCita.</p>
                <a href="<c:url value='/login'/>" class="btn access-button public-action">Iniciar sesión <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></a>
            </div>
            <div class="home-visual" aria-hidden="true">
                <div class="home-emblem"><img src="<c:url value='/assets/img/tooth.svg'/>" width="108" height="108" alt=""></div>
                <span>OdontoCita</span>
            </div>
        </section>
        <section class="home-features" aria-labelledby="features-title">
            <p class="eyebrow">Funciones del sistema</p>
            <h2 id="features-title">Herramientas para el día a día del consultorio</h2>
            <div class="home-feature-grid">
                <article class="surface home-feature">
                    <span class="public-feature-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#patients'/>"/></svg></span>
                    <h3>Pacientes</h3>
                    <p class="muted mb-0">Encuentra fichas por DNI, nombres o apellidos y consulta los datos del paciente.</p>
                </article>
                <article class="surface home-feature">
                    <span class="public-feature-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg></span>
                    <h3>Citas</h3>
                    <p class="muted mb-0">Consulta la agenda, registra citas y gestiona cambios de horario según tu rol.</p>
                </article>
                <article class="surface home-feature">
                    <span class="public-feature-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#clock'/>"/></svg></span>
                    <h3>Disponibilidad</h3>
                    <p class="muted mb-0">Consulta las franjas libres del odontólogo para una fecha.</p>
                </article>
                <article class="surface home-feature">
                    <span class="public-feature-icon"><svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#dashboard'/>"/></svg></span>
                    <h3>Panel inicial</h3>
                    <p class="muted mb-0">Revisa los indicadores, las próximas citas y la actividad de la agenda.</p>
                </article>
            </div>
        </section>
    </main>
    <footer class="public-footer">
        <div class="public-shell public-footer-inner">
            <strong>OdontoCita</strong>
            <span>Gestión para consultorios odontológicos</span>
        </div>
    </footer>
</body>
</html>
