<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="msg" value="${requestScope['jakarta.servlet.error.message']}" />
<c:set var="esConexion" value="${fn:containsIgnoreCase(msg, 'Connection') or fn:containsIgnoreCase(msg, 'timed out')
                                  or fn:containsIgnoreCase(msg, 'conexi')}" />
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>SIGEPPI · Error</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/recursos/css/estilos.css?v=20261031b">
</head>
<body>
<div class="login-form" style="min-height:100vh">
    <div class="caja-login tarjeta">
        <c:choose>
            <c:when test="${requestScope['jakarta.servlet.error.status_code'] == 403}">
                <h2>Acceso no permitido</h2>
                <p class="sub">Su rol no tiene permiso para entrar a este módulo.</p>
            </c:when>
            <c:when test="${requestScope['jakarta.servlet.error.status_code'] == 404}">
                <h2>Página no encontrada</h2>
                <p class="sub">La dirección no existe o fue cambiada. Use el menú para llegar a la pantalla que busca.</p>
            </c:when>
            <c:when test="${esConexion}">
                <h2>La base de datos no respondió</h2>
                <p class="sub">El servidor de base de datos tardó demasiado (puede estar "despertando" si estuvo inactivo).
                    <b>Espere unos segundos y vuelva a intentar.</b> Sus datos no se perdieron: la operación no se realizó.</p>
                <a class="btn ancho" style="margin-bottom:10px" href="javascript:history.back()">Volver a intentar</a>
            </c:when>
            <c:otherwise>
                <h2>Ocurrió un problema</h2>
                <p class="sub">No se pudo completar la operación. Si el error continúa, revise que la base de datos esté
                    disponible y que los datos de <b>db.properties</b> sean correctos.</p>
                <p class="detalle"><c:out value="${requestScope['jakarta.servlet.error.message']}" /></p>
            </c:otherwise>
        </c:choose>
        <a class="btn primario ancho" href="${pageContext.request.contextPath}/inicio">Volver al inicio</a>
    </div>
</div>
</body>
</html>
