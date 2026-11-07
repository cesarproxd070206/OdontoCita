<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Iniciar sesión | OdontoCita</title>
    <layout:designStyles/>
    <link rel="stylesheet" href="<c:url value='/assets/css/public.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/access.css'/>">
</head>
<body class="public-page">
    <layout:publicHeader showLogin="false"/>
    <main class="public-shell login-layout" id="contenido-principal" tabindex="-1">
        <div class="surface login-shell">
            <section class="login-panel" aria-labelledby="login-panel-title">
                <img class="login-mark" src="<c:url value='/assets/img/tooth.svg'/>" width="58" height="58" alt="">
                <p class="eyebrow">OdontoCita</p>
                <h2 id="login-panel-title">El espacio de trabajo de tu consultorio.</h2>
                <p>Consulta tu agenda, las fichas de pacientes y los horarios disponibles desde tu cuenta.</p>
            </section>
            <section class="login-card" aria-labelledby="login-title">
                <p class="eyebrow">Acceso al consultorio</p>
                <h1 id="login-title">Iniciar sesión</h1>
                <p class="muted">Ingresa con tu cuenta del consultorio.</p>
                <c:if test="${not empty requestScope.loginError}">
                    <p class="alert alert-danger" role="alert" id="login-error"><c:out value="${requestScope.loginError}"/></p>
                </c:if>
                <form action="<c:url value='/login'/>" method="post"
                      aria-describedby="${not empty requestScope.loginError ? 'login-error' : ''}">
                    <input type="hidden" name="csrf" value="<c:out value='${requestScope.csrfToken}'/>">
                    <div class="mb-3">
                        <label for="username" class="form-label">Usuario</label>
                        <div class="login-field">
                            <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#user'/>"/></svg>
                            <input class="form-control" id="username" name="username" autocomplete="username"
                                   maxlength="60" required>
                        </div>
                    </div>
                    <div class="mb-4">
                        <label for="password" class="form-label">Contraseña</label>
                        <div class="login-field">
                            <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#lock'/>"/></svg>
                            <input class="form-control" type="password" id="password" name="password"
                                   autocomplete="current-password" maxlength="72" required>
                        </div>
                    </div>
                    <button class="btn access-button public-action w-100" type="submit">Ingresar <svg class="oc-icon" aria-hidden="true" focusable="false"><use href="<c:url value='/assets/img/icons.svg#arrow'/>"/></svg></button>
                </form>
                <p class="mt-3 mb-0"><a class="oc-action-link" href="<c:url value='/activar-cuenta'/>">Activar cuenta con invitación</a></p>
            </section>
        </div>
    </main>
</body>
</html>
