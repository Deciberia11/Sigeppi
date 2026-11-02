<%@ page pageEncoding="UTF-8" %>
<%@ include file="/vista/comun/cabecera.jspf" %>
<%-- Control de stock de insumos y lotes (Encargado de Almacén, Jefe de Producción, Administrador) --%>
<c:set var="urlLimpiar" value="${ctx}/stock" />
<c:set var="puedeSolicitar" value="${rol == 'ENCARGADO_ALMACEN' or rol == 'ADMINISTRADOR'}" />
<div class="cabecera-pag">
    <div><h1>Stock de insumos y lotes</h1>
        <p>Stock por insumo con alerta de stock mínimo, y lotes con saldo ordenados por vencimiento (primero vence, primero sale).</p></div>
    <c:if test="${rol == 'ENCARGADO_ALMACEN'}"><div class="acciones"><a class="btn primario" href="${ctx}/insumo">+ Registrar ingreso</a></div></c:if>
</div>

<%-- Alerta automática: siempre visible, no depende de los filtros (Nielsen 1) --%>
<c:choose>
    <c:when test="${not empty bajoMinimo}">
        <div class="alerta aviso" role="status">
            <div>
                <b>${fn:length(bajoMinimo)} insumo(s) por debajo del stock mínimo.</b>
                Reponga estos insumos para no detener la producción:
                <ul>
                    <c:forEach var="b" items="${bajoMinimo}">
                        <li><b><c:out value="${b.nombre}" /></b>:
                            <fmt:formatNumber value="${b.stockActual}" pattern="#,##0.###" /> de
                            <fmt:formatNumber value="${b.stockMinimo}" pattern="#,##0.###" /> ${b.unidadMedida}
                            <c:if test="${b.sinStock}"> <span class="etiqueta rojo">sin stock</span></c:if>
                            <c:if test="${puedeSolicitar}"> · <a href="${ctx}/solicitud?idInsumo=${b.idInsumo}">solicitar compra</a></c:if></li>
                    </c:forEach>
                </ul>
                <a class="btn chico" style="margin-top:8px" href="${ctx}/stock?estado=bajo">Ver solo los insumos bajo el mínimo</a>
            </div>
        </div>
    </c:when>
    <c:otherwise>
        <div class="alerta ok" role="status">Todos los insumos están sobre su stock mínimo.</div>
    </c:otherwise>
</c:choose>

<%-- Filtros (GET): se pueden compartir o guardar como favorito --%>
<form method="get" action="${ctx}/stock" class="tarjeta filtros" data-auto>
    <h3>Filtrar</h3>
    <div class="form">
        <div class="campo c4"><label for="fq">Buscar</label>
            <input type="search" id="fq" name="q" value="<c:out value='${filtro.texto}'/>" placeholder="Insumo, código de lote o proveedor"></div>
        <div class="campo c2"><label for="fclase">Tipo</label>
            <select id="fclase" name="clase">
                <option value="">Todos</option>
                <option value="perecible" ${filtro.perecible == true ? 'selected' : ''}>Perecible</option>
                <option value="seco" ${filtro.perecible == false ? 'selected' : ''}>Seco</option>
            </select></div>
        <div class="campo c2"><label for="festado">Estado del stock</label>
            <select id="festado" name="estado">
                <option value="">Todos</option>
                <option value="bajo" ${filtro.estadoStock == 'BAJO_MINIMO' ? 'selected' : ''}>Bajo el mínimo</option>
                <option value="sin" ${filtro.estadoStock == 'SIN_STOCK' ? 'selected' : ''}>Sin stock</option>
                <option value="normal" ${filtro.estadoStock == 'NORMAL' ? 'selected' : ''}>Normal</option>
            </select></div>
        <div class="campo c2"><label for="fvenc">Vencimiento del lote</label>
            <select id="fvenc" name="venc">
                <option value="">Todos</option>
                <option value="vencidos" ${filtro.vencimiento == 'VENCIDOS' ? 'selected' : ''}>Vencidos</option>
                <option value="7" ${filtro.vencimiento == 'PROX_7' ? 'selected' : ''}>Vencen en 7 días</option>
                <option value="30" ${filtro.vencimiento == 'PROX_30' ? 'selected' : ''}>Vencen en 30 días</option>
                <option value="vigentes" ${filtro.vencimiento == 'VIGENTES' ? 'selected' : ''}>Vigentes</option>
            </select></div>
        <div class="campo c2"><label for="fprov">Proveedor</label>
            <select id="fprov" name="proveedor">
                <option value="0">Todos</option>
                <c:forEach var="p" items="${proveedores}">
                    <option value="${p.idProveedor}" ${filtro.idProveedor == p.idProveedor ? 'selected' : ''}><c:out value="${p.razonSocial}" /></option>
                </c:forEach>
            </select></div>
        <div class="campo c12 acciones-filtro">
            <button type="submit" class="btn primario">Buscar</button>
            <a class="btn" href="${urlLimpiar}">Limpiar</a>
            <span class="ayuda" style="margin:0">El tipo y la búsqueda se aplican a las dos tablas; el estado, a los insumos; el vencimiento y el proveedor, a los lotes.</span>
        </div>
    </div>
</form>
<%@ include file="/vista/comun/filtrosActivos.jspf" %>

<%-- ------------------------------------------------ insumos --%>
<div class="tarjeta">
    <div class="barra-resultados">
        <div><b>Insumos</b> <span class="resumen">· ${fn:length(insumos)} resultado(s), primero los que están bajo el mínimo</span></div>
        <c:set var="reporteExport" value="stock" /><c:set var="hayDatos" value="${not empty insumos}" />
        <%@ include file="/vista/comun/botonesExportar.jspf" %>
    </div>
    <div class="tabla-wrap"><table class="tabla">
        <thead><tr><th>Insumo</th><th>Tipo</th><th class="num">Stock actual</th><th class="num">Stock mínimo</th>
            <th style="min-width:140px">Cobertura</th><th class="num">Valor en stock</th><th>Estado</th>
            <c:if test="${puedeSolicitar}"><th></th></c:if></tr></thead>
        <tbody>
        <c:forEach var="i" items="${insumos}">
            <tr>
                <td><b><c:out value="${i.nombre}" /></b></td>
                <td>${i.perecible ? 'Perecible' : 'Seco'}</td>
                <td class="num"><fmt:formatNumber value="${i.stockActual}" pattern="#,##0.###" /> ${i.unidadMedida}</td>
                <td class="num"><fmt:formatNumber value="${i.stockMinimo}" pattern="#,##0.###" /> ${i.unidadMedida}</td>
                <td title="${i.cobertura}% del mínimo">
                    <div class="cobertura"><div class="pista"><div class="relleno ${i.cobertura < 100 ? 'bajo' : (i.cobertura < 130 ? 'justo' : '')}" style="width:${i.cobertura / 2}%"></div><span class="meta"></span></div></div>
                </td>
                <td class="num">S/ <fmt:formatNumber value="${i.valorStock}" pattern="#,##0.00" /></td>
                <td><span class="etiqueta ${i.sinStock ? 'rojo' : (i.bajoMinimo ? 'ambar' : 'verde')}">${i.sinStock ? 'Sin stock' : (i.bajoMinimo ? 'Bajo el mínimo' : 'Normal')}</span></td>
                <c:if test="${puedeSolicitar}">
                    <td><c:if test="${i.bajoMinimo}">
                        <a class="btn chico" href="${ctx}/solicitud?idInsumo=${i.idInsumo}" title="Sugerido: <fmt:formatNumber value='${i.sugeridoCompra}' pattern='#,##0.###' /> ${i.unidadMedida}">Solicitar compra</a></c:if></td>
                </c:if>
            </tr>
        </c:forEach>
        <c:if test="${empty insumos}"><tr class="vacio"><td colspan="8">Ningún insumo coincide con los filtros. <a href="${urlLimpiar}">Quitar filtros</a></td></tr></c:if>
        </tbody>
    </table></div>
    <div class="leyenda"><span><i style="background:var(--rojo)"></i>Bajo el mínimo</span><span><i style="background:var(--ambar)"></i>Cerca del mínimo</span>
        <span><i style="background:var(--verde)"></i>Suficiente</span><span>La línea vertical marca el stock mínimo (100&nbsp;%).</span></div>
</div>

<%-- ------------------------------------------------ lotes --%>
<div class="tarjeta">
    <div class="barra-resultados">
        <div><b>Lotes con saldo</b> <span class="resumen">· ${fn:length(lotes)} lote(s), del más próximo a vencer al más lejano</span></div>
        <c:set var="reporteExport" value="lotes" /><c:set var="hayDatos" value="${not empty lotes}" />
        <%@ include file="/vista/comun/botonesExportar.jspf" %>
    </div>
    <div class="tabla-wrap"><table class="tabla">
        <thead><tr><th>Lote</th><th>Insumo</th><th>Proveedor</th><th>Ingreso</th><th>Vencimiento</th><th class="num">Inicial</th>
            <th class="num">Disponible</th><th style="min-width:90px">Usado</th><th class="num">Costo unit.</th><th class="num">Valor saldo</th></tr></thead>
        <tbody>
        <c:forEach var="l" items="${lotes}">
            <tr>
                <td><b><c:out value="${l.codigo}" /></b></td>
                <td><c:out value="${l.insumo.nombre}" /></td>
                <td><c:out value="${l.proveedor.razonSocial}" /></td>
                <td>${l.fechaIngresoTexto}</td>
                <td><span class="etiqueta ${l.diasParaVencer < 0 ? 'rojo' : (l.diasParaVencer <= 7 ? 'ambar' : 'verde')}">${l.fechaVencimientoTexto}<c:choose>
                    <c:when test="${l.diasParaVencer < 0}"> · vencido</c:when>
                    <c:when test="${l.diasParaVencer == 0}"> · vence hoy</c:when>
                    <c:when test="${l.diasParaVencer <= 7}"> · ${l.diasParaVencer} día(s)</c:when></c:choose></span></td>
                <td class="num"><fmt:formatNumber value="${l.cantidadInicial}" pattern="#,##0.###" /></td>
                <td class="num"><b><fmt:formatNumber value="${l.cantidadDisponible}" pattern="#,##0.###" /> ${l.insumo.unidadMedida}</b></td>
                <td title="${l.porcentajeUsado}% consumido"><div class="cobertura"><div class="pista"><div class="relleno justo" style="width:${l.porcentajeUsado}%"></div></div></div></td>
                <td class="num">S/ <fmt:formatNumber value="${l.costoUnitario}" pattern="#,##0.00" /></td>
                <td class="num">S/ <fmt:formatNumber value="${l.valorDisponible}" pattern="#,##0.00" /></td>
            </tr>
        </c:forEach>
        <c:if test="${empty lotes}"><tr class="vacio"><td colspan="10">No hay lotes con saldo para estos filtros.</td></tr></c:if>
        </tbody>
    </table></div>
</div>
<%@ include file="/vista/comun/pie.jspf" %>
