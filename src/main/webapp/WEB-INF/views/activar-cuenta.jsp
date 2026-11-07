<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="layout" tagdir="/WEB-INF/tags" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Activar cuenta | OdontoCita</title>
    <layout:designStyles/>
    <link rel="stylesheet" href="<c:url value='/assets/css/public.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/access.css'/>">
</head>
<body class="public-page">
    <layout:publicHeader showLogin="false"/>
    <main class="public-shell login-layout" id="contenido-principal" tabindex="-1">
        <div class="surface login-shell">
            <section class="login-panel" aria-labelledby="activacion-info">
                <img class="login-mark" src="<c:url value='/assets/img/tooth.svg'/>" width="58" height="58" alt="">
                <p class="eyebrow">OdontoCita</p>
                <h2 id="activacion-info">Tu cuenta personal</h2>
                <p>Activa tu cuenta con la invitación que recibiste en el consultorio. El código vence en 24 horas.</p>
            </section>
            <section class="login-card" aria-labelledby="activacion-titulo">
                <p class="eyebrow">Acceso del paciente</p>
                <h1 id="activacion-titulo">${activada ? 'Cuenta activada' : 'Activar cuenta'}</h1>
                <c:choose>
                    <c:when test="${activada}">
                        <p class="alert alert-success" role="status">Tu cuenta quedó vinculada a tu ficha. Ya puedes iniciar sesión para entrar al Portal del Paciente.</p>
                    </c:when>
                    <c:otherwise>
                        <c:if test="${not empty error}"><p class="alert alert-danger" role="alert"><c:out value="${error}"/></p></c:if>
                        <form action="<c:url value='/activar-cuenta'/>" method="post">
                            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                            <div class="mb-3">
                                <label class="form-label" for="codigo">Código de invitación</label>
                                <input class="form-control" id="codigo" name="codigo" type="password" maxlength="43" autocomplete="off" required>
                            </div>
                            <div class="mb-3">
                                <label class="form-label" for="usuario">Nombre de usuario</label>
                                <input class="form-control" id="usuario" name="usuario" maxlength="60" minlength="3" autocomplete="username" aria-describedby="usuario-ayuda" required>
                                <div class="form-text" id="usuario-ayuda">Usa letras sin tildes, números, puntos, guiones o guiones bajos.</div>
                            </div>
                            <div class="mb-3">
                                <label class="form-label" for="password">Contraseña</label>
                                <input class="form-control" id="password" name="password" type="password" minlength="12" maxlength="72" autocomplete="new-password" aria-describedby="password-ayuda" required>
                                <div class="form-text" id="password-ayuda">Usa al menos 12 caracteres. El límite es de 72 bytes.</div>
                            </div>
                            <div class="mb-4">
                                <label class="form-label" for="confirmacion">Confirmar contraseña</label>
                                <input class="form-control" id="confirmacion" name="confirmacion" type="password" maxlength="72" autocomplete="new-password" required>
                            </div>
                            <button class="btn access-button public-action w-100" type="submit">Activar mi cuenta</button>
                        </form>
                    </c:otherwise>
                </c:choose>
                <p class="mt-3 mb-0"><a class="oc-action-link" href="<c:url value='/login'/>">Volver al inicio de sesión</a></p>
            </section>
        </div>
    </main>
</body>
</html>
