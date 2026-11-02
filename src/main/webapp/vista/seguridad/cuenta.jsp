<%@ page pageEncoding="UTF-8" %>
<%@ include file="/vista/comun/cabecera.jspf" %>
<%-- Mi perfil: datos personales, foto y contraseña (todos los roles) --%>
<div class="cabecera-pag">
    <div><h1>Mi perfil</h1><p>Actualice sus datos personales, su foto y su contraseña.</p></div>
    <div class="acciones">
        <a class="btn peligro" href="${ctx}/logout" data-confirmar="¿Desea cerrar sesión?">Cerrar sesión</a>
    </div>
</div>

<div class="rejilla dos">
    <%-- ------------------------------------------------ foto de perfil --%>
    <section class="tarjeta" id="foto">
        <h3>Foto de perfil</h3>
        <div class="perfil-foto">
            <c:choose>
                <c:when test="${u.tieneFoto}"><img class="avatar grande" id="vistaFoto" src="${ctx}/foto?id=${u.idUsuario}&v=${u.versionFoto}" alt="Foto de perfil"></c:when>
                <c:otherwise><span class="avatar grande" id="vistaIniciales"><c:out value="${u.iniciales}" /></span>
                    <img class="avatar grande oculto" id="vistaFoto" alt="Vista previa"></c:otherwise>
            </c:choose>
            <div>
                <form method="post" action="${ctx}/cuenta" enctype="multipart/form-data" id="formFoto">
                    <input type="hidden" name="accion" value="foto">
                    <label class="btn" for="archivoFoto">Elegir imagen…</label>
                    <input type="file" id="archivoFoto" name="foto" accept="image/jpeg,image/png,image/webp" class="oculto" required>
                    <button type="submit" class="btn primario" id="btnSubirFoto" disabled>Guardar foto</button>
                    <p class="ayuda" id="ayudaFoto">JPG, PNG o WEBP. Máximo 2 MB.</p>
                </form>
                <c:if test="${u.tieneFoto}">
                    <form method="post" action="${ctx}/cuenta" data-confirmar="¿Quitar su foto de perfil?">
                        <input type="hidden" name="accion" value="quitarFoto">
                        <button type="submit" class="btn chico peligro">Quitar foto</button>
                    </form>
                </c:if>
            </div>
        </div>
        <table class="tabla resumen-cuenta">
            <tr><td>Usuario</td><td><b><c:out value="${u.nombreUsuario}" /></b></td></tr>
            <tr><td>Rol</td><td>${fn:replace(rol, '_', ' ')}</td></tr>
            <c:if test="${not empty u.tienda}"><tr><td>Tienda</td><td><c:out value="${u.tienda.nombre}" /></td></tr></c:if>
            <tr><td>Último acceso anterior</td><td>${empty u.ultimoAccesoTexto ? '—' : u.ultimoAccesoTexto}</td></tr>
        </table>
        <p class="ayuda">El usuario, el rol y la tienda solo los cambia el Administrador. La sesión se cierra sola a los 15 minutos sin actividad (RNF-02).</p>
    </section>

    <%-- ------------------------------------------------ datos personales --%>
    <form method="post" action="${ctx}/cuenta" class="tarjeta" id="datos">
        <input type="hidden" name="accion" value="perfil">
        <h3>Datos personales</h3>
        <div class="form">
            <div class="campo c6">
                <label for="nombres">Nombres <span class="req">*</span></label>
                <input id="nombres" name="nombres" maxlength="60" required value="<c:out value='${u.nombres}'/>" autocomplete="given-name">
            </div>
            <div class="campo c6">
                <label for="apellidos">Apellidos <span class="req">*</span></label>
                <input id="apellidos" name="apellidos" maxlength="60" required value="<c:out value='${u.apellidos}'/>" autocomplete="family-name">
            </div>
            <div class="campo c6">
                <label for="correo">Correo</label>
                <input type="email" id="correo" name="correo" maxlength="100" value="<c:out value='${u.correo}'/>" placeholder="nombre@deliciasdelvalle.pe" autocomplete="email">
            </div>
            <div class="campo c6">
                <label for="telefono">Teléfono</label>
                <input type="tel" id="telefono" name="telefono" maxlength="15" pattern="\+?[0-9 ]{6,15}" value="<c:out value='${u.telefono}'/>" placeholder="987654321" autocomplete="tel">
            </div>
            <div class="campo c12"><button type="submit" class="btn primario">Guardar datos</button></div>
        </div>
    </form>
</div>

<%-- ------------------------------------------------ contraseña --%>
<form method="post" action="${ctx}/cuenta" class="tarjeta" id="seguridad">
    <input type="hidden" name="accion" value="clave">
    <h3>Cambiar contraseña</h3>
    <div class="form">
        <div class="campo c4">
            <label for="actual">Contraseña actual <span class="req">*</span></label>
            <input type="password" id="actual" name="actual" required autocomplete="current-password">
        </div>
        <div class="campo c4">
            <label for="nueva">Nueva contraseña <span class="req">*</span></label>
            <input type="password" id="nueva" name="nueva" required minlength="8" autocomplete="new-password">
        </div>
        <div class="campo c4">
            <label for="confirmar">Repita la nueva contraseña <span class="req">*</span></label>
            <input type="password" id="confirmar" name="confirmar" required minlength="8" autocomplete="new-password">
        </div>
        <div class="campo c12"><span class="ayuda">Mínimo 8 caracteres, con letras y números. Use una contraseña que no comparta con nadie (RNF-01).</span></div>
        <div class="campo c4"><button type="submit" class="btn primario">Guardar contraseña</button></div>
    </div>
</form>

<script>
    // contraseña: mismas reglas que en el servidor
    document.getElementById('seguridad').addEventListener('submit', function (e) {
        var n = document.getElementById('nueva').value, c = document.getElementById('confirmar').value;
        if (n !== c) { e.preventDefault(); alert('La confirmación no coincide con la nueva contraseña.'); }
        else if (n.length < 8 || !/[A-Za-z]/.test(n) || !/\d/.test(n)) {
            e.preventDefault(); alert('La nueva contraseña debe tener al menos 8 caracteres, con letras y números.');
        }
    });
    // foto: vista previa y control de tamaño antes de subir
    (function () {
        var input = document.getElementById('archivoFoto'), btn = document.getElementById('btnSubirFoto'),
            ayuda = document.getElementById('ayudaFoto'), img = document.getElementById('vistaFoto'),
            ini = document.getElementById('vistaIniciales');
        input.addEventListener('change', function () {
            var f = input.files[0];
            btn.disabled = true;
            if (!f) { return; }
            if (['image/jpeg', 'image/png', 'image/webp'].indexOf(f.type) < 0) {
                ayuda.textContent = 'El archivo debe ser una imagen JPG, PNG o WEBP.'; input.value = ''; return;
            }
            if (f.size > 2 * 1024 * 1024) {
                ayuda.textContent = 'La imagen pesa ' + (f.size / 1048576).toFixed(1) + ' MB; el máximo es 2 MB.'; input.value = ''; return;
            }
            img.src = URL.createObjectURL(f);
            img.classList.remove('oculto');
            if (ini) { ini.classList.add('oculto'); }
            ayuda.textContent = f.name + ' · pulse "Guardar foto" para confirmar.';
            btn.disabled = false;
        });
    })();
</script>
<%@ include file="/vista/comun/pie.jspf" %>
