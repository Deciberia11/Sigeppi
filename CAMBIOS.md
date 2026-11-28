# Registro de cambios - SIGEPPI

## 2026-11-28
### Boleta o factura en Registrar Pedido (CUS02)
- En "4. Pago" el vendedor elige **Boleta** o **Factura**. El botón y la ayuda cambian según la elección.
  - **Boleta**: el DNI del cliente es opcional; si se escribe debe tener 8 dígitos.
  - **Factura**: el RUC es obligatorio y debe tener 11 dígitos; sin RUC no se emite.
- Cada tipo tiene su serie por tienda (`B001` boleta, `F001` factura) y su propio correlativo. El comprobante muestra el DNI/RUC cuando se indicó.
- Se valida en pantalla (`pedido.js`) y de nuevo en el servidor (`PedidoService.validarComprobante`); si falla, el formulario conserva lo escrito. Todo se guarda en la misma transacción del pedido (RNF-08). Totales, IGV, reportes y paneles no cambian.
- **Base de datos**: `sql/04_comprobante_boleta_factura.sql` agrega `com_documento` y su restricción. **Ejecutarlo en la BD existente**; las boletas ya emitidas siguen válidas. `01_sigeppi_db.sql` ya lo incluye para instalaciones nuevas.
- `PedidoService.registrarPedido` ahora recibe `tipoComprobante` y `documento`.
- Pruebas: `comprobante_*` (3) en `ReglasNegocioTest`.

## 2026-11-27
### Solicitud de compra automática por stock mínimo (Avance 2: Tabla 18)
- Cuando una orden de producción deja un insumo por debajo de su stock mínimo (ESC13) y ese insumo no tiene una compra pendiente, SIGEPPI genera la solicitud de compra en la misma transacción de la orden. Si ya hay una pendiente no se crea otra.
- Cantidad solicitada: lo necesario para volver al doble del stock mínimo (`FACTOR_REPOSICION = 2` en `InventarioService`). La solicitud queda PENDIENTE, sin proveedor (como las del ESC11) y a nombre del Jefe de Producción que registró la orden.
- La alerta que ve el Jefe de Producción ahora indica el número de la solicitud generada; la acción queda en la auditoría como `SOLICITUD_AUTOMATICA` (con la IP).
- `registrarSalidaPorProduccion` recibe la IP para la auditoría (`ProduccionService` la envía).
- Prueba: `tabla18_solicitudAutomaticaReponeHastaElDobleDelMinimo` en `ReglasNegocioTest`.

### Correo automático al proveedor (Ciclo 2, Avance 2: Tablas 25 y 26)
- Al crear una solicitud de compra (`/solicitud`) con proveedor que tiene correo, SIGEPPI le envía el aviso por SMTP (puerto 587, STARTTLS, certificado verificado contra el servidor).
- El envío corre en un hilo aparte (`ExecutorService`, `CorreoService`): el usuario no espera y, si el correo falla o no hay SMTP configurado, la solicitud igual queda registrada (el motivo queda en el log de Tomcat).
- Sin librerías externas (igual que la exportación a Excel/PDF). `AppContextListener` detiene el hilo al redesplegar.
- **Configuración (RNF-18)**: `SIGEPPI_SMTP_HOST`, `SIGEPPI_SMTP_PORT` (587), `SIGEPPI_SMTP_USER`, `SIGEPPI_SMTP_PASS`, `SIGEPPI_SMTP_FROM` y `SIGEPPI_SMTP_STARTTLS` (true), en `db.properties` o variables de entorno. Si `SIGEPPI_SMTP_HOST` está vacío no se envía nada. Plantilla en `db.properties.example`.
- Las solicitudes que genera el Jefe de Producción por faltantes (ESC11) no llevan proveedor, por eso no envían correo.
- Pruebas: `CorreoServiceTest` (3 pruebas con un servidor SMTP falso: autenticación, cuerpo en UTF-8, rechazo de correos con saltos de línea y clave rechazada).

## 2026-10-31 (segunda entrega)
### Correcciones
- **Tildes y ñ ("Ã³", "Â·")**: todas las JSP declaran `<%@ page pageEncoding="UTF-8" %>` (además del `jsp-config` de `web.xml`).
- **"Ingreso de insumos" se colgaba**: `InsumoServlet.mostrarFormulario()` se llamaba a sí mismo sin fin y hacía consultas en cada vuelta; eso además agotaba las conexiones (error de "Planificar orden").
- **"Connection is not available, request timed out"**: el pool (`ConexionBDSingleton`) se ajustó para PostgreSQL en la nube (Neon/Azure): no guarda conexiones ociosas, las renueva antes de que el servidor las corte, valida en 3 s y espera hasta 20 s a que la BD "despierte". `AppContextListener` cierra el pool al redesplegar.
- La página de error explica en lenguaje simple cuando la BD no responde y ofrece "Volver a intentar".

### Exportación a Excel y PDF (patrón Strategy)
- Paquete `reporte`: `ReporteTabla` (datos del reporte), `ReporteExportStrategy` (interfaz), `ExcelReporteExportStrategy` (.xlsx), `PdfReporteExportStrategy` (.pdf) y `ReporteExportFactory`. Sin librerías externas.
- `ExportarServlet` (`/exportar?reporte=...&formato=xlsx|pdf`) con permisos por rol y `ExportacionService`, que arma cada reporte con los mismos filtros de la pantalla.
- Reportes: stock de insumos, lotes con saldo, salidas por producción, consumo de insumos, ventas y órdenes de producción.
- Cada reporte lleva: empresa, título, periodo, usuario y fecha/hora de generación, filtros aplicados, encabezados, totales, resumen y (en PDF) "Página X de Y" con el encabezado de la tabla repetido en cada página. El Excel trae formato de moneda/fecha, filtro automático, encabezado inmovilizado y configuración de impresión.

### Filtros (en el servidor, patrón Builder)
- `InventarioFiltro` y `ProduccionFiltro` (Builder) + `ConsultaSqlBuilder` (arma el WHERE con parámetros).
- **Stock y lotes**: búsqueda, tipo, estado del stock, vencimiento y proveedor. Los insumos **bajo el mínimo se muestran automáticamente** en una alerta arriba y salen primero en la tabla; columna de cobertura y valor del stock.
- **Salidas por producción**: rango de fechas (por defecto 30 días), insumo, tipo y búsqueda; insumo, lote, costo y usuario en cada fila; totales.
- **Consumo de insumos**: rango de fechas, insumo y tipo; costo y % del costo.
- **Órdenes de producción**: búsqueda (N.° u producto), estado y fecha de producción. **Planificar orden**: tienda, tipo de pedido, fecha de entrega y búsqueda.
- Filtros activos como "chips" que se quitan con un clic, atajos de periodo (Hoy, 7 días, Este mes…) y "Limpiar filtros".

### Dashboards
- **Encargado de almacén**: valor del inventario, cobertura del stock frente al mínimo, entradas vs. salidas de 14 días, lotes por vencimiento (con enlace a cada grupo) e insumos más consumidos.
- **Jefe de producción**: pedidos por planificar, órdenes en proceso (y unidades), terminadas del mes, insumos bajo el mínimo y órdenes de los últimos 14 días.
- Órdenes de producción con nueva interfaz en tarjetas; planificar orden con contador de pedidos marcados y entregas urgentes resaltadas.

### Heurísticas de Nielsen aplicadas
| # | Heurística | Dónde se ve |
|---|---|---|
| 1 | Visibilidad del estado del sistema | Chips de filtros activos, "N resultados", aviso "Generando el PDF…", contador de pedidos marcados, alerta automática de bajo mínimo |
| 2 | Relación con el mundo real | Fechas dd/mm/aaaa, montos en S/, términos del negocio (lote, FEFO, encargo) |
| 3 | Control y libertad | Quitar cada filtro con un clic, "Limpiar filtros", "Cancelar", "Volver a intentar" |
| 4 | Consistencia y estándares | Mismo bloque de filtros y mismos botones Excel/PDF en todas las pantallas |
| 5 | Prevención de errores | "Hasta" no puede ser menor que "Desde", rango máx. 1 año, botón Registrar deshabilitado sin pedidos, confirmaciones |
| 6 | Reconocer antes que recordar | Combos de insumo/proveedor/tienda en vez de escribir códigos; atajos de periodo |
| 7 | Flexibilidad y eficiencia | Los combos filtran al cambiar, Enter para buscar, URLs con filtros que se pueden guardar |
| 8 | Diseño estético y minimalista | Tarjetas, gráficos simples, colores con significado (rojo = bajo mínimo) |
| 9 | Ayudar a reconocer y corregir errores | Mensajes en lenguaje simple con la solución ("Acorte el periodo", "Espere unos segundos…") |
| 10 | Ayuda y documentación | "¿Cómo funciona?" en Planificar orden, textos de ayuda en filtros y leyendas en gráficos |

## 2026-10-31
### Arquitectura: capa de datos con patrón Repository
- El paquete `dao` pasa a llamarse `repository` y `dao.postgres` pasa a `repository.impl`.
- Interfaces `*DAO` → `*Repository` (ej. `UsuarioRepository`); implementaciones `*DAOImpl` → `*RepositoryImpl`.
- `DAOFactory` → `RepositoryAbstractFactory` (patrón Abstract Factory) y `PostgresDAOFactory` → `PostgresRepositoryFactory`.
- `ConexionBD` → `ConexionBDSingleton` (patrón Singleton).
- Patrón Builder para los criterios de búsqueda: `UsuarioFiltro.builder()...build()`.
- Nuevos DTO: `PaginaDTO<T>` (resultados paginados) y `FotoPerfilDTO`.

| Paquete | Contenido | Patrón |
|---|---|---|
| `modelo` | Entidades, DTO, excepciones, `UsuarioFiltro` | Builder, DTO |
| `repository` | Interfaces `*Repository` y `RepositoryAbstractFactory` | Repository, Abstract Factory |
| `repository.impl` | `*RepositoryImpl` (JDBC/PostgreSQL) y `PostgresRepositoryFactory` | Repository, Abstract Factory |
| `servicio` | `*Service` (reglas de negocio) | Service Layer |
| `controlador` | Servlets y `AutenticacionFilter` | MVC (Controller), Intercepting Filter, Post/Redirect/Get |
| `util` | `ConexionBDSingleton`, `PasswordUtil` | Singleton |

### Mi perfil
- Nueva página **Mi perfil** (`/cuenta`): editar nombres, apellidos, correo y teléfono; subir o quitar la foto de perfil (JPG/PNG/WEBP, máx. 2 MB, guardada en la BD); cambiar contraseña.
- Menú de usuario en la barra superior (clic en el nombre/foto): Mi perfil, Cambiar contraseña y **Cerrar sesión**.
- La foto se muestra con `/foto?id=...` (`FotoPerfilServlet`).

### Usuarios (Administración)
- Filtros: texto (usuario, nombre o correo), rol, tienda, estado y rango de fechas (de registro o de último acceso).
- Paginación en la base de datos (`LIMIT/OFFSET` + `COUNT`): ya no se cargan todos los usuarios a la vez. 10, 20 o 50 por página.
- Después de editar, activar/desactivar o restablecer clave se vuelve a la misma búsqueda y página.

### Corrección de tildes y ñ
- `web.xml`: todas las JSP se leen en UTF-8 (`<jsp-config>`). Antes salían textos como "mÃ¡s", "prÃ³ximos" o "Â·".

### Base de datos
- `sql/03_perfil_y_filtros_usuario.sql`: agrega `usu_correo`, `usu_telefono`, `usu_foto`, `usu_foto_tipo`, `usu_fecha_registro` e índices. **Ejecutarlo en la BD existente** (local y Azure). `01_sigeppi_db.sql` ya incluye estas columnas para instalaciones nuevas.

## 2026-10-24
### Seguridad
- Se agregó `.gitignore`: `src/main/resources/db.properties` (credenciales de la BD), `target/` y archivos privados de NetBeans ya no se suben a GitHub.
- Se agregó `src/main/resources/db.properties.example` como plantilla sin contraseñas.

### Despliegue
- Proyecto migrado a **Tomcat 10.1** (Jakarta EE 10, Java 17).
- Se agregó `Dockerfile` (Maven + Tomcat 10.1) y `.dockerignore`. La conexión a la BD se pasa con las variables de entorno `SIGEPPI_DB_URL`, `SIGEPPI_DB_USER` y `SIGEPPI_DB_PASS`.

## Cómo configurar el proyecto después de clonarlo
1. Copiar `src/main/resources/db.properties.example` como `db.properties` (misma carpeta).
2. Completar URL, usuario y contraseña de PostgreSQL.
3. En NetBeans: Clean and Build → Run (servidor Tomcat 10.1).
