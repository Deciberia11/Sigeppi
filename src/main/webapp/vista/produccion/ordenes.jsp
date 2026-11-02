<%@ page pageEncoding="UTF-8" %>
<%@ include file="/vista/comun/cabecera.jspf" %>
<%-- Seguimiento de órdenes de producción (Jefe de Producción) --%>
<c:set var="urlLimpiar" value="${ctx}/orden?accion=ordenes" />
<div class="cabecera-pag">
    <div><h1>Órdenes de producción</h1>
        <p>Al terminar una orden, sus pedidos pasan a LISTO PARA ENTREGA y la tienda puede entregarlos (RN007).</p></div>
    <div class="acciones"><a class="btn primario" href="${ctx}/orden">+ Planificar orden</a></div>
</div>

<div class="rejilla kpis">
    <a class="kpi ambar" href="${ctx}/orden?accion=ordenes&amp;estado=EN_PROCESO"><span>En proceso</span><b>${enProceso}</b><small>órdenes por terminar</small></a>
    <div class="kpi"><span>Unidades por elaborar</span><b><fmt:formatNumber value="${unidades}" pattern="#,##0" /></b><small>en las órdenes en proceso</small></div>
    <a class="kpi verde" href="${ctx}/orden?accion=ordenes&amp;estado=TERMINADA"><span>Terminadas</span><b>${fn:length(ordenes) - enProceso}</b><small>en el listado</small></a>
    <a class="kpi azul" href="${ctx}/orden"><span>Pedidos por planificar</span><b>&rarr;</b><small>registrar una nueva orden</small></a>
</div>

<form method="get" action="${ctx}/orden" class="tarjeta filtros" data-auto>
    <input type="hidden" name="accion" value="ordenes">
    <h3>Filtrar</h3>
    <div class="form">
        <div class="campo c3"><label for="fq">Buscar</label>
            <input type="search" id="fq" name="q" value="<c:out value='${filtro.texto}'/>" placeholder="N.° de orden o producto"></div>
        <div class="campo c3"><label for="festado">Estado</label>
            <select id="festado" name="estado">
                <option value="">Todos</option>
                <option value="EN_PROCESO" ${filtro.estado == 'EN_PROCESO' ? 'selected' : ''}>En proceso</option>
                <option value="TERMINADA" ${filtro.estado == 'TERMINADA' ? 'selected' : ''}>Terminada</option>
            </select></div>
        <div class="campo c2"><label for="fdesde">Producción desde</label><input type="date" id="fdesde" name="desde" value="${filtro.desde}"></div>
        <div class="campo c2"><label for="fhasta">hasta</label><input type="date" id="fhasta" name="hasta" value="${filtro.hasta}"></div>
        <div class="campo c2 acciones-filtro"><button type="submit" class="btn primario">Buscar</button><a class="btn" href="${urlLimpiar}">Limpiar</a></div>
    </div>
    <div class="rangos"><span>Periodo rápido:</span>
        <button type="button" data-rango="hoy">Hoy</button><button type="button" data-rango="7">Últimos 7 días</button>
        <button type="button" data-rango="mes">Este mes</button><button type="button" data-rango="mesAnterior">Mes anterior</button></div>
</form>
<%@ include file="/vista/comun/filtrosActivos.jspf" %>

<div class="barra-resultados">
    <span class="resumen">${fn:length(ordenes)} orden(es) · primero las que están en proceso</span>
    <c:set var="reporteExport" value="ordenes" /><c:set var="hayDatos" value="${not empty ordenes}" />
    <%@ include file="/vista/comun/botonesExportar.jspf" %>
</div>

<div class="ordenes-lista">
    <c:forEach var="o" items="${ordenes}">
        <article class="orden ${o.estado}">
            <div class="cab">
                <div><b>Orden N.° ${o.idOrden}</b>
                    <small>Producción del ${o.fechaProduccionTexto} · <c:out value="${o.jefe.nombreCompleto}" /></small></div>
                <span class="etiqueta ${o.estado}">${o.enProceso ? 'En proceso' : 'Terminada'}</span>
            </div>
            <div class="productos">
                <c:forEach var="d" items="${o.detalles}"><span><b>${d.cantidad}</b><c:out value="${d.nombreProducto}" /></span></c:forEach>
            </div>
            <c:if test="${not empty o.observacion}"><p class="ayuda" style="margin:0"><c:out value="${o.observacion}" /></p></c:if>
            <div class="pie-orden">
                <span class="datos"><fmt:formatNumber value="${o.totalUnidades}" pattern="#,##0" /> unidades · ${o.nroPedidos} pedido(s)</span>
                <span class="en-linea">
                    <a class="btn chico" href="${ctx}/estadoPedido?estado=${o.enProceso ? 'EN_PRODUCCION' : 'LISTO_ENTREGA'}">Ver pedidos</a>
                    <c:if test="${o.enProceso}">
                        <form method="post" action="${ctx}/orden" data-confirmar="¿Terminar la orden N.° ${o.idOrden}? Sus ${o.nroPedidos} pedido(s) pasarán a LISTO PARA ENTREGA. Esta acción no se puede deshacer.">
                            <input type="hidden" name="accion" value="terminar">
                            <input type="hidden" name="idOrden" value="${o.idOrden}">
                            <button type="submit" class="btn chico exito">Terminar producción</button>
                        </form>
                    </c:if>
                </span>
            </div>
        </article>
    </c:forEach>
</div>
<c:if test="${empty ordenes}">
    <div class="tarjeta vacio-bloque">
        <c:choose>
            <c:when test="${filtro.activo}">Ninguna orden coincide con los filtros. <a href="${urlLimpiar}">Quitar filtros</a></c:when>
            <c:otherwise>Todavía no hay órdenes de producción. <a href="${ctx}/orden">Planifique la primera</a>.</c:otherwise>
        </c:choose>
    </div>
</c:if>
<%@ include file="/vista/comun/pie.jspf" %>
