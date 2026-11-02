<%@ page pageEncoding="UTF-8" %>
<%@ include file="/vista/comun/cabecera.jspf" %>
<%-- Administración de usuarios (RNF-10, RNF-16: un usuario y clave por trabajador, acceso según su rol) --%>
<div class="cabecera-pag">
    <div><h1>Usuarios</h1><p>Cuentas de los trabajadores. Cada rol solo ve los módulos que le corresponden.</p></div>
    <div class="acciones"><a class="btn" href="${ctx}/admin?entidad=usuarios">+ Nuevo usuario</a></div>
</div>
<form method="post" action="${ctx}/admin" class="tarjeta" id="formUsuario">
    <input type="hidden" name="entidad" value="usuarios">
    <input type="hidden" name="accion" value="guardar">
    <input type="hidden" name="id" value="0">
    <input type="hidden" name="filtros" value="<c:out value='${qs}'/>">
    <h3 data-titulo="Editar usuario">Nuevo usuario</h3>
    <div class="form">
        <div class="campo"><label>Usuario <span class="req">*</span></label><input name="nombreUsuario" maxlength="30" required pattern="[A-Za-z0-9._]{4,30}"></div>
        <div class="campo"><label>Nombres <span class="req">*</span></label><input name="nombres" maxlength="60" required></div>
        <div class="campo"><label>Apellidos <span class="req">*</span></label><input name="apellidos" maxlength="60" required></div>
        <div class="campo"><label>Rol <span class="req">*</span></label>
            <select name="idRol" id="selRol">
                <option value="1">Vendedor de Tienda</option>
                <option value="2">Jefe de Producción</option>
                <option value="3">Encargado de Almacén</option>
                <option value="4">Administrador</option>
            </select></div>
        <div class="campo" id="campoTienda"><label>Tienda (vendedores)</label>
            <select name="idTienda">
                <option value="0">— Ninguna —</option>
                <c:forEach var="t" items="${tiendas}"><option value="${t.idTienda}"><c:out value="${t.nombre}" /></option></c:forEach>
            </select></div>
        <div class="campo solo-nuevo"><label>Contraseña inicial <span class="req">*</span></label>
            <input name="clave" type="text" minlength="8" placeholder="mín. 8, letras y números"></div>
        <div class="campo c6" style="flex-direction:row;gap:8px">
            <button type="submit" class="btn primario">Guardar</button>
            <a class="btn" href="${ctx}/admin?entidad=usuarios">Cancelar</a></div>
    </div>
</form>
<%-- Búsqueda con filtros (GET). La BD devuelve solo la página pedida: no se cargan todos los usuarios a la vez. --%>
<c:set var="f" value="${filtro}" />
<form method="get" action="${ctx}/admin" class="tarjeta filtros" id="formFiltros">
    <input type="hidden" name="entidad" value="usuarios">
    <h3>Buscar usuarios</h3>
    <div class="form">
        <div class="campo c4"><label for="fq">Usuario, nombre o correo</label>
            <div class="buscador" style="max-width:none"><svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/></svg>
                <input type="search" id="fq" name="q" value="<c:out value='${f.texto}'/>" placeholder="Ej. rosa, vendedor1"></div></div>
        <div class="campo c2"><label for="frol">Rol</label>
            <select id="frol" name="rol">
                <option value="0">Todos</option>
                <option value="1" ${f.idRol == 1 ? 'selected' : ''}>Vendedor</option>
                <option value="2" ${f.idRol == 2 ? 'selected' : ''}>Jefe de Producción</option>
                <option value="3" ${f.idRol == 3 ? 'selected' : ''}>Encargado de Almacén</option>
                <option value="4" ${f.idRol == 4 ? 'selected' : ''}>Administrador</option>
            </select></div>
        <div class="campo c3"><label for="ftienda">Tienda</label>
            <select id="ftienda" name="tienda">
                <option value="0">Todas</option>
                <c:forEach var="t" items="${tiendas}"><option value="${t.idTienda}" ${f.idTienda == t.idTienda ? 'selected' : ''}><c:out value="${t.nombre}" /></option></c:forEach>
            </select></div>
        <div class="campo c3"><label for="festado">Estado</label>
            <select id="festado" name="estado">
                <option value="">Todos</option>
                <option value="activo" ${f.estado == true ? 'selected' : ''}>Activos</option>
                <option value="inactivo" ${f.estado == false ? 'selected' : ''}>Inactivos</option>
            </select></div>
        <div class="campo c3"><label for="fcampo">Filtrar fechas por</label>
            <select id="fcampo" name="campoFecha">
                <option value="registro" ${f.campoFecha == 'REGISTRO' ? 'selected' : ''}>Fecha de registro</option>
                <option value="acceso" ${f.campoFecha == 'ULTIMO_ACCESO' ? 'selected' : ''}>Último acceso</option>
            </select></div>
        <div class="campo c3"><label for="fdesde">Desde</label><input type="date" id="fdesde" name="desde" value="${f.desde}"></div>
        <div class="campo c3"><label for="fhasta">Hasta</label><input type="date" id="fhasta" name="hasta" value="${f.hasta}"></div>
        <div class="campo c3" style="flex-direction:row;gap:8px">
            <button type="submit" class="btn primario">Buscar</button>
            <a class="btn" href="${ctx}/admin?entidad=usuarios">Limpiar</a></div>
    </div>
</form>

<div class="herramientas">
    <span class="resumen">
        <c:choose>
            <c:when test="${pagina.totalElementos == 0}">Sin resultados</c:when>
            <c:otherwise>Mostrando <b>${pagina.desde}–${pagina.hasta}</b> de <b>${pagina.totalElementos}</b> usuarios</c:otherwise>
        </c:choose>
    </span>
    <label class="en-linea">Por página
        <select name="tam" form="formFiltros" onchange="this.form.submit()">
            <c:forEach var="n" items="${[10, 20, 50]}"><option value="${n}" ${pagina.tamanoPagina == n ? 'selected' : ''}>${n}</option></c:forEach>
        </select></label>
</div>
<div class="tabla-wrap"><table class="tabla" id="tablaUsuarios">
    <thead><tr><th>Usuario</th><th>Nombre</th><th>Rol</th><th>Tienda</th><th>Registrado</th><th>Último acceso</th><th>Estado</th><th>Acciones</th></tr></thead>
    <tbody>
    <c:forEach var="x" items="${pagina.elementos}">
        <tr class="${x.estado ? '' : 'inactivo'}">
            <td><span class="usuario-celda">
                <c:choose>
                    <c:when test="${x.tieneFoto}"><img class="avatar chico" src="${ctx}/foto?id=${x.idUsuario}" alt=""></c:when>
                    <c:otherwise><span class="avatar chico"><c:out value="${x.iniciales}" /></span></c:otherwise>
                </c:choose>
                <b><c:out value="${x.nombreUsuario}" /></b></span></td>
            <td><c:out value="${x.nombreCompleto}" /><c:if test="${not empty x.correo}"><br><small class="ayuda"><c:out value="${x.correo}" /></small></c:if></td>
            <td>${fn:replace(x.rol.nombre, '_', ' ')}</td>
            <td><c:out value="${x.tienda.nombre}" /></td>
            <td>${x.fechaRegistroTexto}</td>
            <td>${empty x.ultimoAccesoTexto ? '—' : x.ultimoAccesoTexto}</td>
            <td><span class="etiqueta ${x.estado ? 'verde' : 'gris'}">${x.estado ? 'Activo' : 'Inactivo'}</span></td>
            <td class="en-linea">
                <button type="button" class="btn chico" data-editar="formUsuario" data-f-id="${x.idUsuario}"
                        data-f-nombreUsuario="<c:out value='${x.nombreUsuario}'/>" data-f-nombres="<c:out value='${x.nombres}'/>"
                        data-f-apellidos="<c:out value='${x.apellidos}'/>" data-f-idRol="${x.rol.idRol}"
                        data-f-idTienda="${empty x.tienda ? 0 : x.tienda.idTienda}">Editar</button>
                <form method="post" action="${ctx}/admin" data-confirmar="¿${x.estado ? 'Desactivar' : 'Activar'} al usuario ${x.nombreUsuario}?">
                    <input type="hidden" name="entidad" value="usuarios"><input type="hidden" name="accion" value="estado">
                    <input type="hidden" name="filtros" value="<c:out value='${qs}'/>">
                    <input type="hidden" name="id" value="${x.idUsuario}"><input type="hidden" name="activo" value="${not x.estado}">
                    <button type="submit" class="btn chico ${x.estado ? 'peligro' : 'exito'}">${x.estado ? 'Desactivar' : 'Activar'}</button>
                </form>
                <form method="post" action="${ctx}/admin" class="form-clave">
                    <input type="hidden" name="entidad" value="usuarios"><input type="hidden" name="accion" value="clave">
                    <input type="hidden" name="filtros" value="<c:out value='${qs}'/>">
                    <input type="hidden" name="id" value="${x.idUsuario}"><input type="hidden" name="clave" value="">
                    <button type="submit" class="btn chico">Restablecer clave</button>
                </form>
            </td>
        </tr>
    </c:forEach>
    <c:if test="${empty pagina.elementos}"><tr class="vacio"><td colspan="8">No hay usuarios con esos filtros.</td></tr></c:if>
    </tbody>
</table></div>

<c:if test="${pagina.totalPaginas > 1}">
    <%-- enlaces de página que conservan los filtros --%>
    <c:url var="base" value="/admin">
        <c:param name="entidad" value="usuarios" />
        <c:param name="q" value="${f.texto}" />
        <c:param name="rol" value="${empty f.idRol ? 0 : f.idRol}" />
        <c:param name="tienda" value="${empty f.idTienda ? 0 : f.idTienda}" />
        <c:param name="estado" value="${empty f.estado ? '' : (f.estado ? 'activo' : 'inactivo')}" />
        <c:param name="campoFecha" value="${f.campoFecha == 'ULTIMO_ACCESO' ? 'acceso' : 'registro'}" />
        <c:param name="desde" value="${f.desde}" />
        <c:param name="hasta" value="${f.hasta}" />
        <c:param name="tam" value="${pagina.tamanoPagina}" />
    </c:url>
    <nav class="paginacion" aria-label="Páginas">
        <c:choose>
            <c:when test="${pagina.tieneAnterior}"><a class="btn chico" href="${base}&p=${pagina.pagina - 1}">‹ Anterior</a></c:when>
            <c:otherwise><span class="btn chico deshabilitado">‹ Anterior</span></c:otherwise>
        </c:choose>
        <c:set var="ini" value="${pagina.pagina - 2 < 1 ? 1 : pagina.pagina - 2}" />
        <c:set var="fin" value="${ini + 4 > pagina.totalPaginas ? pagina.totalPaginas : ini + 4}" />
        <c:forEach var="n" begin="${ini}" end="${fin}">
            <a class="btn chico ${n == pagina.pagina ? 'actual' : ''}" href="${base}&p=${n}">${n}</a>
        </c:forEach>
        <c:choose>
            <c:when test="${pagina.tieneSiguiente}"><a class="btn chico" href="${base}&p=${pagina.pagina + 1}">Siguiente ›</a></c:when>
            <c:otherwise><span class="btn chico deshabilitado">Siguiente ›</span></c:otherwise>
        </c:choose>
        <span class="ayuda">Página ${pagina.pagina} de ${pagina.totalPaginas}</span>
    </nav>
</c:if>
<script>
    // pedir la nueva clave al restablecer
    document.querySelectorAll('.form-clave').forEach(function (f) {
        f.addEventListener('submit', function (e) {
            var c = prompt('Nueva contraseña para este usuario (mínimo 8 caracteres, con letras y números):');
            if (!c) { e.preventDefault(); e.stopImmediatePropagation(); return; }
            f.elements['clave'].value = c;
        });
    });
    // la tienda solo aplica a vendedores
    var rol = document.getElementById('selRol');
    function verTienda() { document.getElementById('campoTienda').style.opacity = rol.value === '1' ? '1' : '.45'; }
    rol.addEventListener('change', verTienda); verTienda();
</script>
<%@ include file="/vista/comun/pie.jspf" %>
