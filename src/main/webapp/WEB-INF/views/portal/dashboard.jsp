<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<layout:privateLayout title="Portal del Paciente" section="portal">
    <header class="surface content-card oc-profile-header portal-welcome">
        <p class="eyebrow">Portal del Paciente</p>
        <h1>Hola, <c:out value="${patientName}"/></h1>
        <p class="muted mb-0">Este es tu espacio personal en OdontoCita. Aquí podrás consultar tu información del consultorio.</p>
    </header>
    <section aria-labelledby="portal-secciones">
        <div class="mb-3">
            <h2 id="portal-secciones">Tu espacio</h2>
            <p class="muted mb-0">Estas secciones se habilitarán en próximas etapas.</p>
        </div>
        <div class="row row-cols-1 row-cols-sm-2 g-3">
            <div class="col">
                <article id="mis-citas" class="surface content-card portal-card h-100">
                    <span class="portal-icon"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg></span>
                    <div><h3>Mis citas</h3><p class="muted mb-0">Podrás consultar tus citas con el consultorio.</p></div>
                    <span class="portal-status">Próximamente</span>
                </article>
            </div>
            <div class="col">
                <article id="mis-atenciones" class="surface content-card portal-card h-100">
                    <span class="portal-icon"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg></span>
                    <div><h3>Mis atenciones</h3><p class="muted mb-0">Aquí encontrarás tus atenciones odontológicas.</p></div>
                    <span class="portal-status">Próximamente</span>
                </article>
            </div>
            <div class="col">
                <article id="mis-pagos" class="surface content-card portal-card h-100">
                    <span class="portal-icon"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#id-card'/>"/></svg></span>
                    <div><h3>Mis pagos</h3><p class="muted mb-0">Podrás consultar tus pagos cuando esta sección esté disponible.</p></div>
                    <span class="portal-status">Próximamente</span>
                </article>
            </div>
            <div class="col">
                <article id="mi-perfil" class="surface content-card portal-card h-100">
                    <span class="portal-icon"><svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#user'/>"/></svg></span>
                    <div><h3>Mi perfil</h3><p class="muted mb-0">Aquí podrás consultar tus datos personales.</p></div>
                    <span class="portal-status">Próximamente</span>
                </article>
            </div>
        </div>
    </section>
</layout:privateLayout>
