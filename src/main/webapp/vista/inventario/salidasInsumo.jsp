<%@ page pageEncoding="UTF-8" %>
<%@ include file="/vista/comun/cabecera.jspf" %>
<%-- CUS05 - Registrar Salida de Insumos por Producción (consulta del kardex con filtros) --%>
<c:set var="urlLimpiar" value="${ctx}/insumo?accion=salidas" />
<div class="cabecera-pag">
    <div><h1>Salidas de insumos por producción</h1>
        <p>Insumos que salieron del almacén para las órdenes de producción, descontados por lote: primero vence, primero sale (FEFO).</p></div>
    <div class="acciones"><a class="btn" href="${ctx}/stock">Ver stock</a></div>
</div>

<form method="get" action="${ctx}/insumo" class="tarjeta filtros" data-auto>
    <input type="hidden" name="accion" value="salidas">
    <h3>Filtrar</h3>
    <div class="form">
        <div class="campo c2"><label for="fdesde">Desde <span class="req">*</span></label><input type="date" id="fdesde" name="desde" value="${filtro.desde}" required></div>
        <div class="campo c2"><label for="fhasta">Hasta <span class="req">*</span></label><input type="date" id="fhasta" name="hasta" value="${filtro.hasta}" required></div>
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
        <div class="campo c3"><label for="fq">Buscar</label>
            <input type="search" id="fq" name="q" value="<c:out value='${filtro.texto}'/>" placeholder="Lote, N.° de orden o motivo"></div>
        <div class="campo c12 acciones-filtro">
            <button type="submit" class="btn primario">Buscar</button>
            <a class="btn" href="${urlLimpiar}">Limpiar</a>
        </div>
    </div>
    <div class="rangos"><span>Periodo rápido:</span>
        <button type="button" data-rango="hoy">Hoy</button><button type="button" data-rango="7">Últimos 7 días</button>
        <button type="button" data-rango="30">Últimos 30 días</button><button type="button" data-rango="mes">Este mes</button>
        <button type="button" data-rango="mesAnterior">Mes anterior</button></div>
</form>
<%@ include file="/vista/comun/filtrosActivos.jspf" %>

<div class="rejilla kpis">
    <div class="kpi"><span>Movimientos de salida</span><b>${fn:length(salidas)}</b><small>en el periodo filtrado</small></div>
    <div class="kpi azul"><span>Órdenes atendidas</span><b>${empty nroOrdenes ? 0 : nroOrdenes}</b><small>órdenes de producción</small></div>
    <div class="kpi ambar"><span>Costo de insumos</span><b>S/ <fmt:formatNumber value="${empty costoTotal ? 0 : costoTotal}" pattern="#,##0.00" /></b><small>valorizado al costo del lote</small></div>
    <a class="kpi" href="${ctx}/stock?estado=bajo"><span>¿Hay que reponer?</span><b>&rarr;</b><small>ver insumos bajo el mínimo</small></a>
</div>

<div class="tarjeta">
    <div class="barra-resultados">
        <div><b>Detalle de salidas</b> <span class="resumen">· de la más reciente a la más antigua</span></div>
        <c:set var="reporteExport" value="salidas" /><c:set var="hayDatos" value="${not empty salidas}" />
        <%@ include file="/vista/comun/botonesExportar.jspf" %>
    </div>
    <div class="tabla-wrap"><table class="tabla">
        <thead><tr><th>Fecha y hora</th><th>Insumo</th><th>Lote</th><th>Orden</th><th class="num">Cantidad</th>
            <th class="num">Costo unit.</th><th class="num">Costo total</th><th>Registró</th></tr></thead>
        <tbody>
        <c:forEach var="m" items="${salidas}">
            <tr>
                <td>${m.fechaTexto}</td>
                <td><b><c:out value="${m.nombreInsumo}" /></b></td>
                <td><c:out value="${m.codigoLote}" /></td>
                <td><c:choose><c:when test="${empty m.idOrden}">—</c:when>
                    <c:otherwise><a href="${ctx}/insumo?accion=salidas&amp;orden=${m.idOrden}&amp;desde=${filtro.desde}&amp;hasta=${filtro.hasta}" title="Ver solo esta orden">N.° ${m.idOrden}</a></c:otherwise></c:choose></td>
                <td class="num"><fmt:formatNumber value="${m.cantidad}" pattern="#,##0.###" /> ${m.unidad}</td>
                <td class="num">S/ <fmt:formatNumber value="${m.costoUnitario}" pattern="#,##0.00" /></td>
                <td class="num">S/ <fmt:formatNumber value="${m.costoTotal}" pattern="#,##0.00" /></td>
                <td><c:out value="${m.nombreUsuario}" /></td>
            </tr>
        </c:forEach>
        <c:if test="${empty salidas}">
            <tr class="vacio"><td colspan="8">No hay salidas en el periodo y filtros seleccionados. Pruebe con un periodo más amplio.</td></tr>
        </c:if>
        </tbody>
        <c:if test="${not empty salidas}">
            <tfoot><tr><td colspan="6"><b>Total</b></td><td class="num"><b>S/ <fmt:formatNumber value="${costoTotal}" pattern="#,##0.00" /></b></td><td></td></tr></tfoot>
        </c:if>
    </table></div>
</div>
<%@ include file="/vista/comun/pie.jspf" %>
