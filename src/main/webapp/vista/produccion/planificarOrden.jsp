<%@ page pageEncoding="UTF-8" %>
<%@ include file="/vista/comun/cabecera.jspf" %>
<%-- CUS04 - Registrar Orden de Producción (RN004, RN008) + CUS05 --%>
<c:set var="urlLimpiar" value="${ctx}/orden" />
<div class="cabecera-pag">
    <div><h1>Planificar orden de producción</h1>
        <p>Marque los pedidos REGISTRADOS que entrarán a producción. El sistema calcula los insumos con la receta estándar (RN004) y los descuenta del almacén.</p></div>
    <div class="acciones"><a class="btn" href="${ctx}/orden?accion=ordenes">Ver órdenes</a><a class="btn" href="${ctx}/stock">Ver stock</a></div>
</div>

<details class="ayuda-pagina">
    <summary>¿Cómo funciona?</summary>
    <ol style="margin:8px 0 0 18px;padding:0">
        <li>Filtre si lo necesita (por tienda, tipo o fecha de entrega) y marque los pedidos.</li>
        <li>Pulse <b>Registrar orden</b>. Si falta algún insumo, el sistema le mostrará cuáles y le permitirá generar la solicitud de compra (RN008).</li>
        <li>Los pedidos pasan a EN PRODUCCIÓN y los insumos se descuentan por lote (primero vence, primero sale).</li>
    </ol>
</details>

<c:if test="${not empty alertas}">
    <div class="alerta aviso"><div><b>Alertas de stock mínimo:</b>
        <ul><c:forEach var="a" items="${alertas}"><li><c:out value="${a}" /></li></c:forEach></ul></div></div>
</c:if>

<c:if test="${not empty faltantes}">
    <div class="tarjeta" style="border-color:#f0c3c0">
        <div class="titulo">Insumos que no alcanzan <small>RN008: genere la solicitud de compra y vuelva a registrar la orden</small></div>
        <div class="tabla-wrap"><table class="tabla">
            <thead><tr><th>Insumo</th><th class="num">Requerido</th><th class="num">Disponible</th><th class="num">Falta</th><th>Generar solicitud de compra</th></tr></thead>
            <tbody>
            <c:forEach var="f" items="${faltantes}">
                <tr>
                    <td><b><c:out value="${f.insumo.nombre}" /></b></td>
                    <td class="num"><fmt:formatNumber value="${f.requerido}" pattern="#,##0.###" /> ${f.insumo.unidadMedida}</td>
                    <td class="num"><span class="etiqueta rojo"><fmt:formatNumber value="${f.disponible}" pattern="#,##0.###" /> ${f.insumo.unidadMedida}</span></td>
                    <td class="num"><b><fmt:formatNumber value="${f.cantidadFaltante}" pattern="#,##0.###" /></b></td>
                    <td>
                        <form method="post" action="${ctx}/orden" class="en-linea">
                            <input type="hidden" name="accion" value="solicitud">
                            <input type="hidden" name="idInsumo" value="${f.insumo.idInsumo}">
                            <input type="number" name="cantidad" step="0.001" min="0.001" style="width:130px" aria-label="Cantidad a solicitar"
                                   value="<fmt:formatNumber value='${f.cantidadFaltante}' pattern='0.###' />">
                            <button type="submit" class="btn chico">Generar solicitud</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table></div>
    </div>
</c:if>

<form method="get" action="${ctx}/orden" class="tarjeta filtros" data-auto>
    <h3>Filtrar pedidos pendientes</h3>
    <div class="form">
        <div class="campo c3"><label for="fq">Buscar</label>
            <input type="search" id="fq" name="q" value="<c:out value='${filtro.texto}'/>" placeholder="N.° de pedido o cliente"></div>
        <div class="campo c3"><label for="ftienda">Tienda</label>
            <select id="ftienda" name="tienda">
                <option value="0">Todas</option>
                <c:forEach var="t" items="${tiendas}"><option value="${t.idTienda}" ${filtro.idTienda == t.idTienda ? 'selected' : ''}><c:out value="${t.nombre}" /></option></c:forEach>
            </select></div>
        <div class="campo c2"><label for="ftipo">Tipo</label>
            <select id="ftipo" name="tipoPedido">
                <option value="">Todos</option>
                <option value="MOSTRADOR" ${filtro.tipoPedido == 'MOSTRADOR' ? 'selected' : ''}>Mostrador</option>
                <option value="ESPECIAL" ${filtro.tipoPedido == 'ESPECIAL' ? 'selected' : ''}>Encargo especial</option>
            </select></div>
        <div class="campo c2"><label for="fdesde">Entrega desde</label><input type="date" id="fdesde" name="desde" value="${filtro.desde}"></div>
        <div class="campo c2"><label for="fhasta">hasta</label><input type="date" id="fhasta" name="hasta" value="${filtro.hasta}"></div>
        <div class="campo c12 acciones-filtro"><button type="submit" class="btn primario">Buscar</button><a class="btn" href="${urlLimpiar}">Limpiar</a></div>
    </div>
    <div class="rangos"><span>Entrega:</span>
        <button type="button" data-rango="hoy">Hoy</button></div>
</form>
<%@ include file="/vista/comun/filtrosActivos.jspf" %>

<form method="post" action="${ctx}/orden" class="tarjeta" id="formOrden"
      data-confirmar="¿Registrar la orden de producción con los pedidos marcados? Se descontarán los insumos del almacén.">
    <input type="hidden" name="accion" value="registrar">
    <div class="titulo">Pedidos pendientes de producción
        <small>${fn:length(pedidos)} de ${totalPendientes} pedido(s)${filtro.activo ? ' (filtrados)' : ''} · los de entrega más cercana primero</small></div>
    <div class="tabla-wrap"><table class="tabla">
        <thead><tr><th style="width:44px"><input type="checkbox" id="marcarTodos" title="Marcar todos los pedidos de la lista" style="width:20px;min-height:0"></th>
            <th>N.°</th><th>Registrado</th><th>Cliente</th><th>Tienda</th><th>Tipo</th><th>Entrega</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="p" items="${pedidos}">
            <tr>
                <td><input type="checkbox" name="idPedido" value="${p.idPedido}" class="chk" style="width:20px;min-height:0" aria-label="Incluir pedido ${p.idPedido}"></td>
                <td><b>${p.idPedido}</b></td>
                <td>${p.fechaRegistroTexto}</td>
                <td><c:out value="${p.cliente.nombres}" /></td>
                <td><c:out value="${p.tienda.nombre}" /></td>
                <td>${p.tipoPedido == 'ESPECIAL' ? '<span class="etiqueta morado">Encargo</span>' : 'Mostrador'}</td>
                <td><c:choose>
                    <c:when test="${empty p.fechaEntrega}">—</c:when>
                    <c:when test="${p.diasParaEntrega <= 1}"><span class="etiqueta urgente">${p.fechaEntregaTexto} · ${p.diasParaEntrega < 0 ? 'atrasado' : (p.diasParaEntrega == 0 ? 'hoy' : 'mañana')}</span></c:when>
                    <c:otherwise>${p.fechaEntregaTexto}</c:otherwise></c:choose></td>
                <td><a class="btn chico" href="${ctx}/estadoPedido?accion=ver&amp;id=${p.idPedido}">Ver</a></td>
            </tr>
        </c:forEach>
        <c:if test="${empty pedidos}">
            <tr class="vacio"><td colspan="8">
                <c:choose>
                    <c:when test="${filtro.activo}">Ningún pedido pendiente coincide con los filtros. <a href="${urlLimpiar}">Quitar filtros</a></c:when>
                    <c:otherwise>No hay pedidos pendientes de producción.</c:otherwise>
                </c:choose></td></tr>
        </c:if>
        </tbody>
    </table></div>
    <div class="seleccion-flotante">
        <span class="ayuda" id="contador" style="margin:0" aria-live="polite">Ningún pedido marcado.</span>
        <button type="submit" class="btn primario" id="btnRegistrar" disabled>Registrar orden de producción</button>
    </div>
</form>
<script>
    (function () {
        var todos = document.getElementById('marcarTodos'), chks = document.querySelectorAll('.chk'),
            btn = document.getElementById('btnRegistrar'), cont = document.getElementById('contador');
        function actualizar() {   // Nielsen 1: el usuario ve cuántos pedidos va a enviar
            var n = 0;
            chks.forEach(function (c) { if (c.checked) { n++; } });
            btn.disabled = n === 0;
            btn.textContent = n === 0 ? 'Registrar orden de producción' : 'Registrar orden con ' + n + ' pedido(s)';
            cont.textContent = n === 0 ? 'Ningún pedido marcado.' : n + ' de ' + chks.length + ' pedido(s) marcados.';
            if (todos) { todos.checked = n > 0 && n === chks.length; }
        }
        if (todos) {
            todos.addEventListener('change', function () {
                chks.forEach(function (c) { c.checked = todos.checked; });
                actualizar();
            });
        }
        chks.forEach(function (c) { c.addEventListener('change', actualizar); });
        actualizar();
    })();
</script>
<%@ include file="/vista/comun/pie.jspf" %>
