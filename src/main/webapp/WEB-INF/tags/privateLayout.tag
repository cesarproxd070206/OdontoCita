<%@ tag pageEncoding="UTF-8" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="section" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<c:set var="identity" value="${pageContext.request.getSession(false).getAttribute('com.odontocita.security.WebSession.user')}"/>
<!doctype html>
<html lang="es">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${title}"/> | OdontoCita</title>
    <layout:designStyles/>
    <link rel="stylesheet" href="<c:url value='/assets/css/access.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/workspace.css'/>">
    <c:if test="${section eq 'portal'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/portal.css'/>">
    </c:if>
    <c:if test="${section eq 'dashboard' or section eq 'tratamientos'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/dashboard.css'/>">
    </c:if>
    <c:if test="${section eq 'tratamientos'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/tratamientos.css'/>">
    </c:if>
    <c:if test="${section eq 'pacientes'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/pacientes.css'/>">
    </c:if>
    <c:if test="${section eq 'citas'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/citas.css'/>">
    </c:if>
    <c:if test="${section eq 'atenciones'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/atenciones.css'/>">
        <script defer src="<c:url value='/assets/js/atenciones.js'/>"></script>
    </c:if>
    <c:if test="${section eq 'odontologos'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/odontologos.css'/>">
    </c:if>
    <c:if test="${section eq 'horarios'}">
        <link rel="stylesheet" href="<c:url value='/assets/css/horarios.css'/>">
    </c:if>
    <script defer src="<c:url value='/assets/js/workspace.js'/>"></script>
</head>
<body>
    <a class="visually-hidden-focusable oc-skip-link" href="#contenido-principal">Ir al contenido principal</a>
    <div class="workspace">
        <header class="workspace-header">
            <div class="workspace-header-inner">
                <button class="btn workspace-menu" type="button" id="abrir-navegacion"
                        popovertarget="navegacion-privada" aria-controls="navegacion-privada">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#menu'/>"/></svg>
                    Menú
                </button>
                <p class="workspace-title"><c:out value="${title}"/></p>
                <c:if test="${not empty identity}">
                    <div class="workspace-identity">
                        <span class="workspace-avatar" aria-hidden="true">
                            <svg class="oc-icon" focusable="false"><use href="<c:url value='/assets/img/icons.svg#user'/>"/></svg>
                        </span>
                        <div class="workspace-account">
                            <strong class="workspace-username"><c:out value="${identity.username()}"/></strong>
                            <span class="workspace-role"><c:out value="${identity.role()}"/></span>
                        </div>
                    </div>
                </c:if>
            </div>
        </header>
        <aside class="workspace-sidebar" id="navegacion-privada" popover="auto" aria-label="Barra lateral">
            <div class="workspace-sidebar-heading">
                <a class="brand workspace-brand" href="<c:url value="${section eq 'portal' ? '/portal' : '/'}"/>">
                    <span class="workspace-logo"><img src="<c:url value='/assets/img/favicon.svg'/>" width="36" height="36" alt=""></span>
                    OdontoCita
                </a>
                <button class="btn workspace-close" type="button" popovertarget="navegacion-privada"
                        popovertargetaction="hide" aria-label="Cerrar menú">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#close'/>"/></svg>
                </button>
            </div>
            <c:choose>
            <c:when test="${section eq 'portal'}">
                <nav class="private-nav" aria-label="Navegación del paciente">
                    <p class="workspace-nav-label">Mi portal</p>
                    <a class="private-nav-link" href="<c:url value='/portal'/>" aria-current="page">
                        <svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#dashboard'/>"/></svg> Inicio
                    </a>
                    <a class="private-nav-link" href="#mis-citas">
                        <svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg> Mis citas
                    </a>
                    <a class="private-nav-link" href="#mis-atenciones">
                        <svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg> Mis atenciones
                    </a>
                    <a class="private-nav-link" href="#mis-pagos">
                        <svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#id-card'/>"/></svg> Mis pagos
                    </a>
                    <a class="private-nav-link" href="#mi-perfil">
                        <svg class="oc-icon" aria-hidden="true"><use href="<c:url value='/assets/img/icons.svg#user'/>"/></svg> Mi perfil
                    </a>
                </nav>
            </c:when>
            <c:otherwise>
            <nav class="private-nav" aria-label="Navegación del consultorio">
                <p class="workspace-nav-label">Consultorio</p>
                <a class="private-nav-link" href="<c:url value='/dashboard'/>" aria-current="${section eq 'dashboard' ? 'page' : 'false'}">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#dashboard'/>"/></svg>
                    Panel inicial
                </a>
                <a class="private-nav-link" href="<c:url value='/pacientes'/>" aria-current="${section eq 'pacientes' ? 'page' : 'false'}">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#patients'/>"/></svg>
                    Pacientes
                </a>
                <a class="private-nav-link" href="<c:url value='/citas'/>" aria-current="${section eq 'citas' ? 'page' : 'false'}">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#calendar'/>"/></svg>
                    Citas
                </a>
                <a class="private-nav-link" href="<c:url value='/atenciones'/>" aria-current="${section eq 'atenciones' ? 'page' : 'false'}">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg>
                    Atenciones
                </a>
                <c:if test="${not empty identity and identity.role() eq 'ADMIN'}">
                    <a class="private-nav-link" href="<c:url value='/tratamientos'/>" aria-current="${section eq 'tratamientos' ? 'page' : 'false'}">
                        <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#activity'/>"/></svg>
                        Tratamientos
                    </a>
                </c:if>
                <a class="private-nav-link" href="<c:url value='/odontologos'/>" aria-current="${section eq 'odontologos' ? 'page' : 'false'}">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#id-card'/>"/></svg>
                    Odontólogos
                </a>
                <a class="private-nav-link" href="<c:url value='/horarios'/>" aria-current="${section eq 'horarios' ? 'page' : 'false'}">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#clock'/>"/></svg>
                    Horarios
                </a>
            </nav>
            </c:otherwise>
            </c:choose>
            <form class="workspace-logout" action="<c:url value='/logout'/>" method="post">
                <input type="hidden" name="csrf" value="<c:out value='${requestScope.csrfToken}'/>">
                <button class="btn workspace-logout-button" type="submit">
                    <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#logout'/>"/></svg>
                    Cerrar sesión
                </button>
            </form>
        </aside>
        <main class="dashboard-main" id="contenido-principal" tabindex="-1"><jsp:doBody/></main>
    </div>
</body>
</html>
