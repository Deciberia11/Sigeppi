<%@ page pageEncoding="UTF-8" %>
<%@ include file="/vista/comun/cabecera.jspf" %>
<%-- Análisis de consumo histórico de insumos (PAQ05 - Reportes) --%>
<c:set var="urlLimpiar" value="${ctx}/reporte?tipo=consumo" />
<div class="cabecera-pag">
    <div><h1>Consumo histórico de insumos</h1>
        <p>Cuánto se consumió de cada insumo en las órdenes de producción y cuánto costó. Sirve para planificar las compras y reducir mermas (ON-02).</p></div>
</div>

<form method="get" action="${ctx}/reporte" class="tarjeta filtros no-imprimir" data-auto>
    <input type="hidden" name="tipo" value="consumo">
    <h3>Filtrar</h3>
    <div class="form">
        <div class="campo c2"><label for="desde">Desde <span class="req">*</span></label><input type="date" name="desde" id="desde" value="${filtro.desde}" required></div>
        <div class="campo c2"><label for="hasta">Hasta <span class="req">*</span></label><input type="date" name="hasta" id="hasta" value="${filtro.hasta}" required></div>
        <div class="campo c3"><label for="finsumo">Insumo</label>
            <select id="finsumo" name="insumo">
                <option value="0">Todos</option>
                <c:forEach var="i" items="${listaInsumos}">
                    <option value="${i.idInsumo}" ${filtro.idInsumo == i.idInsumo ? 'selected' : ''}><c:out value="${i.nombre}" /></option>
                </c:forEach>
            </select></div>
        <div class="campo c2"><label for="fclase">Tipo</label>
            <select id="fclase" name="clase">
                <option value="">Todos</option>
                <option value="perecible" ${filtro.perecible == true ? 'selected' : ''}>Perecible</option>
                <option value="seco" ${filtro.perecible == false ? 'selected' : ''}>Seco</option>
            </select></div>
        <div class="campo c3 acciones-filtro"><button type="submit" class="btn primario">Consultar</button><a class="btn" href="${urlLimpiar}">Limpiar</a></div>
    </div>
    <div class="rangos"><span>Periodo rápido:</span>
        <button type="button" data-rango="7">Últimos 7 días</button><button type="button" data-rango="30">Últimos 30 días</button>
        <button type="button" data-rango="mes">Este mes</button><button type="button" data-rango="mesAnterior">Mes anterior</button>
        <button type="button" data-rango="anio">Este año</button></div>
</form>
<%@ include file="/vista/comun/filtrosActivos.jspf" %>

<div class="tarjeta">
    <div class="barra-resultados">
        <div class="titulo" style="margin:0">Consumo por insumo <small>${filtro.desdeTexto} al ${filtro.hastaTexto}</small></div>
        <c:set var="reporteExport" value="consumo" /><c:set var="hayDatos" value="${not empty filas}" />
        <%@ include file="/vista/comun/botonesExportar.jspf" %>
    </div>
    <c:choose>
        <c:when test="${empty filas}">
            <div class="vacio-bloque">No hubo salidas de insumos en el periodo seleccionado. Pruebe con un periodo más amplio.</div>
        </c:when>
        <c:otherwise>
            <div class="rejilla kpis" style="margin-bottom:16px">
                <div class="kpi ambar"><span>Costo total consumido</span><b>S/ <fmt:formatNumber value="${costoTotal}" pattern="#,##0.00" /></b><small>al costo de cada lote</small></div>
                <div class="kpi"><span>Insumos consumidos</span><b>${fn:length(filas)}</b><small>distintos</small></div>
                <div class="kpi azul"><span>Insumo de mayor costo</span><b style="font-size:18px"><c:out value="${filas[0].insumo}" /></b>
                    <small>S/ <fmt:formatNumber value="${filas[0].costo}" pattern="#,##0.00" /></small></div>
                <a class="kpi" href="${ctx}/stock?estado=bajo"><span>Reposición</span><b>&rarr;</b><small>ver insumos bajo el mínimo</small></a>
            </div>
            <div class="barras" style="margin-bottom:20px">
                <c:forEach var="c" items="${filas}">
                    <div class="barra-fila"><span><c:out value="${c.insumo}" /></span>
                        <div class="pista"><div class="relleno" style="width:${c.porcentaje}%"></div></div>
                        <span class="valor"><fmt:formatNumber value="${c.cantidad}" pattern="#,##0.###" /> ${c.unidad}</span></div>
                </c:forEach>
            </div>
            <div class="tabla-wrap"><table class="tabla">
                <thead><tr><th>Insumo</th><th class="num">Cantidad consumida</th><th>Unidad</th><th class="num">N.° de órdenes</th>
                    <th class="num">Costo</th><th class="num">% del costo</th></tr></thead>
                <tbody>
                <c:forEach var="c" items="${filas}">
                    <tr><td><c:out value="${c.insumo}" /></td><td class="num"><fmt:formatNumber value="${c.cantidad}" pattern="#,##0.###" /></td>
                        <td>${c.unidad}</td><td class="num">${c.nroOrdenes}</td>
                        <td class="num">S/ <fmt:formatNumber value="${c.costo}" pattern="#,##0.00" /></td>
                        <td class="num"><fmt:formatNumber value="${costoTotal == 0 ? 0 : c.costo * 100 / costoTotal}" pattern="0.0" /> %</td></tr>
                </c:forEach>
                </tbody>
                <tfoot><tr><td colspan="4"><b>Total</b></td><td class="num"><b>S/ <fmt:formatNumber value="${costoTotal}" pattern="#,##0.00" /></b></td><td class="num"><b>100 %</b></td></tr></tfoot>
            </table></div>
        </c:otherwise>
    </c:choose>
</div>
<%@ include file="/vista/comun/pie.jspf" %>
