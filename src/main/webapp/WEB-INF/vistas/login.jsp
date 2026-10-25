<%-- Página de inicio de sesión: no usa la plantilla porque todavía no hay menú --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Iniciar sesión · OdontoCita</title>
    <link rel="stylesheet" href="${ctx}/webjars/bootstrap/5.3.8/css/bootstrap.min.css">
    <link rel="stylesheet" href="${ctx}/webjars/bootstrap-icons/1.13.2/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${ctx}/assets/css/odontocita.css">
</head>
<body class="login-fondo d-flex align-items-center min-vh-100">
<main class="container">
    <div class="row justify-content-center">
        <div class="col-sm-9 col-md-6 col-lg-4">
            <div class="text-center text-white mb-4">
                <i class="bi bi-heart-pulse display-4"></i>
                <h1 class="h3 fw-semibold mt-2">OdontoCita</h1>
                <p class="mb-0 opacity-75">Citas, atención y cobro del consultorio</p>
            </div>
            <div class="card border-0 shadow">
                <div class="card-body p-4">
                    <h2 class="h5 mb-3">Iniciar sesión</h2>

                    <c:if test="${not empty error}">
                        <div class="alert alert-danger py-2" role="alert">
                            <i class="bi bi-exclamation-circle"></i> <c:out value="${error}"/>
                        </div>
                    </c:if>
                    <c:if test="${not empty aviso}">
                        <div class="alert alert-success py-2" role="status">
                            <i class="bi bi-check-circle"></i> <c:out value="${aviso}"/>
                        </div>
                    </c:if>

                    <form method="post" action="${ctx}/login" novalidate>
                        <input type="hidden" name="_csrf" value="${csrf}">
                        <div class="mb-3">
                            <label for="username" class="form-label">Usuario</label>
                            <input type="text" class="form-control" id="username" name="username"
                                   value="<c:out value='${username}'/>" autocomplete="username" required autofocus>
                        </div>
                        <div class="mb-3">
                            <label for="password" class="form-label">Contraseña</label>
                            <input type="password" class="form-control" id="password" name="password"
                                   autocomplete="current-password" required>
                        </div>
                        <button type="submit" class="btn btn-odonto w-100">
                            <i class="bi bi-box-arrow-in-right"></i> Entrar
                        </button>
                    </form>
                </div>
            </div>
            <p class="text-center text-white-50 small mt-3">USS · Desarrollo de Aplicaciones · 2026-II</p>
        </div>
    </div>
</main>
</body>
</html>
