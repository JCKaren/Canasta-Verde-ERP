# Canasta Verde ERP

Integra ventas, inventario por sucursal, abastecimiento con proveedores, un dashboard gerencial con 6 KPI calculados desde la base de datos, un chatbot y dos agentes de IA que consultan esos mismos datos.

## Tecnologías

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation, AOP) |
| Base de datos | PostgreSQL 16 (Docker) |
| Migraciones | Flyway |
| Seguridad | JWT (JJWT 0.13) + BCrypt, roles con `@PreAuthorize` |
| Pruebas | JUnit 5, Mockito, AssertJ |
| Colección de API | Postman (`postman/CanastaVerde-ERP.postman_collection.json`) |
| IA | API de Google Gemini (capa gratuita) con *function calling*, llamada por HTTP desde el backend |

## Arquitectura

Clean Architecture en un solo módulo Maven, con dependencias `infrastructure → application → domain`:

```
src/main/java/co/edu/udea/canastaverde
├── domain
│   ├── config        Propiedades de negocio y seguridad, SecurityConfig, reloj del sistema
│   ├── entity        Entidades JPA con sus reglas (descontar stock, transiciones de la orden, etc.)
│   │   └── enums     Enumeraciones del dominio (Rol, EstadoOrden, EstadoVenta, ...)
│   ├── repository    Repositorios Spring Data, proyecciones del dashboard y specification/Filtros
│   ├── exception     Excepciones de negocio con su código HTTP
│   └── security      JWT, filtro de autenticación, roles, permisos y política de acceso por sucursal
├── application
│   ├── audit         Anotación @Auditable y aspecto que escribe la bitácora
│   ├── ia            Chatbot, agentes y motor de function calling (ver "Chatbot y agentes de IA")
│   ├── dto           Request (validados) y Response
│   ├── kpi           Cálculo de KPI (Strategy + Template Method)
│   ├── service       Interfaces de servicio y sus implementaciones (impl)
│   └── support       Utilidades compartidas (PeriodoResolver, búsqueda de recursos, agrupación de ítems)
└── infrastructure
    ├── controller    Controladores REST
    ├── ia            Cliente HTTP de Gemini (GeminiClienteLlm)
    └── handler       Manejo global de errores
```

### Patrones aplicados

| Patrón | Dónde |
|---|---|
| Repository | `domain/repository`, con `BaseRepository` (JPA + Specifications) |
| Specification | `Filtros` compone filtros opcionales (`igual`, `contiene`, `desde`, ...) sin escribir JPQL |
| Strategy | Un `KpiCalculator` por KPI; `DashboardServiceImpl` recibe la lista y los ejecuta en orden |
| Template Method | `AbstractKpiCalculator.calcular()` fija los pasos medir → evaluar meta → interpretar |
| State | `EstadoOrden` define las transiciones válidas `PENDIENTE → APROBADA → RECIBIDA` / `CANCELADA` |
| Factory method | `AlertaStock.generarPara()`, `LoginResponse.bearer()`, `VentaResponse.resumen()/detalle()` |
| Builder | Entidades con Lombok `@Builder` |
| Proxy / AOP | `@Auditable` + `AuditoriaAspect` registra éxito o fallo de cada operación en la bitácora |

## Requisitos

- Java 21
- Maven 3.9+
- Docker Desktop
- Una API key gratuita de Gemini para el chatbot y los agentes (https://aistudio.google.com/apikey)

## Instalación y ejecución

```bash
cd backend
cp .env.example .env
```

Edite `.env` y defina como mínimo `DB_PASSWORD`, `JWT_SECRET` y `GEMINI_API_KEY`. La clave JWT debe estar en Base64 y tener al menos 32 bytes:

```bash
openssl rand -base64 48
```

Levante la base de datos y la aplicación:

```bash
docker compose up -d
mvn spring-boot:run
```

La API queda en `http://localhost:9090/api`. Al iniciar, Flyway crea el esquema (`V1__esquema_inicial.sql`), carga los datos ficticios (`V2__datos_demo.sql`) y crea la vista `v_venta_confirmada` que usa el dashboard (`V3__vista_venta_confirmada.sql`): 4 sucursales, 6 proveedores, 30 productos, 60 clientes, unos 6 meses de ventas, órdenes de compra y alertas.

> En Windows, el puerto 8080 suele estar reservado por Hyper-V/WSL. Por eso el puerto por defecto es 9090; se cambia con `SERVER_PORT`.

Para reiniciar los datos de demostración:

```bash
docker compose down -v
docker compose up -d
```

## Pruebas

```bash
mvn test
```

| Clase | Qué verifica |
|---|---|
| `InventarioTest` | Descuento y reposición de stock, rechazo de stock insuficiente y de cantidades no positivas |
| `OrdenCompraTest` | Transiciones de estado válidas e inválidas, entrega a tiempo, producto de otro proveedor |
| `RolSucursalAccessPolicyTest` | Restricción de cajero y administrador a su sucursal |
| `VentaServiceImplTest` | Venta que descuenta stock y genera alerta, rechazo sin stock, sucursal no autorizada |
| `KpiCalculatorsTest` | Fórmulas de margen bruto, agotamiento y clientes recurrentes, y el caso sin datos |
| `MotorConversacionalTest` | Ciclo de function calling: ejecuta la función pedida, devuelve errores de negocio al modelo, límite de iteraciones y respuesta sin datos |
| `ChatbotServiceTest` | Etiqueta de IA, registro en bitácora y error comprensible cuando la IA no está disponible |
| `AgenteComercialTest` | Clasificación de tendencias (umbral de ±15 %) |
| `AgenteInventarioTest` | Puntaje, prioridad y cantidad sugerida; consulta al agente comercial; resultados sin IA disponible |

### Colección Postman

Importe `postman/CanastaVerde-ERP.postman_collection.json` y ejecútela en orden con el *Collection Runner* sobre una base recién creada. La carpeta **01 Autenticación** guarda los tokens de cada rol. La carpeta **08 Flujo venta - reposición** recorre el proceso de negocio completo y sus casos de error. La carpeta **13 IA - Chatbot y agentes** prueba el chatbot, los dos agentes, la creación de órdenes borrador y la bitácora de IA (las llamadas al modelo aceptan 200 o 503 si no hay API key).

## Usuarios de prueba

Todos usan la contraseña `CanastaVerde2026*`.

| Correo | Rol | Sucursal |
|---|---|---|
| gerente@canastaverde.test | GERENTE | Todas |
| compras@canastaverde.test | COMPRADOR | Todas |
| admin.laureles@canastaverde.test | ADMIN_SUCURSAL | Laureles (1) |
| admin.envigado@canastaverde.test | ADMIN_SUCURSAL | Envigado (2) |
| admin.itagui@canastaverde.test | ADMIN_SUCURSAL | Itagüí (3) |
| admin.bello@canastaverde.test | ADMIN_SUCURSAL | Bello (4) |
| cajero.laureles@canastaverde.test | CAJERO | Laureles (1) |
| cajero.envigado@canastaverde.test | CAJERO | Envigado (2) |
| cajero.itagui@canastaverde.test | CAJERO | Itagüí (3) |
| cajero.bello@canastaverde.test | CAJERO | Bello (4) |

## Endpoints

Todos, excepto el login, requieren `Authorization: Bearer <token>`.

| Método | Ruta | Roles | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | Público | Inicia sesión y devuelve el JWT |
| GET | `/api/auth/me` | Autenticado | Perfil del usuario |
| GET/POST/PUT/DELETE | `/api/categorias` | Lectura: todos · Escritura: GERENTE, COMPRADOR | CRUD de categorías |
| GET/POST/PUT/DELETE, PATCH `/{id}/activar` | `/api/proveedores` | Lectura: GERENTE, COMPRADOR, ADMIN · Escritura: GERENTE, COMPRADOR | CRUD; DELETE desactiva |
| GET/POST/PUT/DELETE, PATCH `/{id}/activar` | `/api/sucursales` | Lectura: todos · Escritura: GERENTE | CRUD; DELETE desactiva |
| GET/POST/PUT/DELETE, PATCH `/{id}/activar` | `/api/productos` | Lectura: todos · Escritura: GERENTE, COMPRADOR | CRUD; valida precio ≥ costo |
| GET/POST/PUT | `/api/clientes` | GERENTE, ADMIN, CAJERO | Registro y consulta paginada |
| GET/POST | `/api/inventarios` | Lectura: todos · Escritura: GERENTE, ADMIN | Inventario por sucursal |
| PATCH | `/api/inventarios/{id}/stock-minimo` | GERENTE, ADMIN | Configura el stock mínimo |
| POST | `/api/ventas` | GERENTE, ADMIN, CAJERO | Registra la venta, descuenta stock y genera alertas |
| GET | `/api/ventas`, `/api/ventas/{id}` | GERENTE, ADMIN, CAJERO | Consulta con filtros |
| POST | `/api/ventas/{id}/anular` | GERENTE, ADMIN | Anula la venta y devuelve el stock |
| GET | `/api/alertas` | GERENTE, ADMIN, COMPRADOR | Alertas de stock por estado y sucursal |
| POST | `/api/alertas/{id}/orden-compra` | GERENTE, ADMIN, COMPRADOR | Crea una orden de compra desde la alerta |
| POST/GET | `/api/ordenes-compra` | GERENTE, ADMIN, COMPRADOR | Orden manual y consulta |
| PATCH | `/api/ordenes-compra/{id}/aprobar` | GERENTE, COMPRADOR | PENDIENTE → APROBADA |
| PATCH | `/api/ordenes-compra/{id}/recibir` | GERENTE, ADMIN | APROBADA → RECIBIDA, suma al inventario |
| PATCH | `/api/ordenes-compra/{id}/cancelar` | GERENTE, ADMIN, COMPRADOR | Cancela la orden |
| GET | `/api/dashboard` | GERENTE, ADMIN, COMPRADOR | KPI, gráficos e interpretación |
| GET | `/api/dashboard/kpis` | GERENTE, ADMIN, COMPRADOR | Solo los KPI |
| GET/POST/DELETE, PATCH `/{id}/activar` | `/api/usuarios` | GERENTE | Gestión de usuarios |
| GET | `/api/bitacora` | GERENTE | Bitácora de operaciones y seguridad (`?tipo=AGENTE` para el chatbot y los agentes) |
| POST | `/api/chat` | GERENTE | Chatbot: pregunta en lenguaje natural sobre los datos del ERP |
| POST | `/api/agentes/comercial` | GERENTE | Agente analista comercial |
| POST | `/api/agentes/inventario` | GERENTE, COMPRADOR | Agente analista de inventario (consulta al agente comercial) |
| POST | `/api/agentes/inventario/ordenes-borrador` | GERENTE, COMPRADOR | Convierte recomendaciones en órdenes PENDIENTES que una persona debe aprobar |

### Filtros del dashboard

`GET /api/dashboard?fechaInicio=2026-09-01&fechaFin=2026-11-30&sucursalId=1&categoriaId=2&granularidad=SEMANA`

| Parámetro | Por defecto |
|---|---|
| `fechaInicio` | Primer día del mes actual |
| `fechaFin` | Hoy |
| `sucursalId` | Todas (para ADMIN_SUCURSAL se fuerza su sucursal) |
| `categoriaId` | Todas |
| `granularidad` | `DIA`, `SEMANA` o `MES` según la longitud del periodo |

La respuesta trae:

- `kpis`: nombre, definición, fórmula, periodo, fuente, valor, meta, si cumple la meta, interpretación y detalle de cada KPI.
- `graficos`: ventas por sucursal, por periodo y por categoría, y el top 10 de productos.
- `interpretacion`: resumen en texto.

## KPI

| # | KPI | Fórmula | Meta |
|---|---|---|---|
| 1 | Ventas totales | Σ subtotal de ventas CONFIRMADAS; crecimiento frente al periodo anterior de igual duración | Crecer ≥ 5 % |
| 2 | Margen bruto | (Σ subtotal − Σ cantidad × costo_unitario) / Σ subtotal × 100 | ≥ 20 % |
| 3 | Nivel de agotamiento | Inventarios con stock 0 / inventarios de productos activos × 100 | ≤ 3 % |
| 4 | Productos de baja rotación | Productos con stock > 0 y menos de 5 unidades vendidas en 30 días | ≤ 10 % del catálogo |
| 5 | Cumplimiento de pedidos | Órdenes recibidas a tiempo / órdenes no canceladas que ya debían entregarse × 100 | ≥ 90 % |
| 6 | Clientes recurrentes | Clientes con más de una venta CONFIRMADA en el periodo | ≥ 30 % de los clientes que compraron |

Los umbrales, metas y demás parámetros de negocio se configuran en `application.properties`, con el prefijo `business.`:

| Propiedad | Uso |
|---|---|
| `business.metas.*` | Meta de cada KPI |
| `business.rotacion.*` | Umbral de unidades, ventana de días y tamaño del listado de baja rotación |
| `business.consultas.maximo-dias-periodo` | Máximo de días que se puede consultar |
| `business.consultas.dias-ventas` / `dias-bitacora` | Periodo por defecto de las consultas de ventas y bitácora |
| `business.reposicion.factor-stock-minimo` | Cantidad sugerida = stock mínimo × factor − stock actual |
| `business.dashboard.*` | Top de productos y umbrales para elegir granularidad día/semana/mes |
| `business.auditoria.longitud-maxima-detalle` | Longitud máxima del detalle en la bitácora |

## Chatbot y agentes de IA

El módulo de IA está en `application/ia` y usa la API de **Google Gemini** (capa gratuita). El modelo nunca recibe la base de datos ni puede escribir en ella: solo puede pedir que el backend ejecute **funciones de negocio** ya existentes (*function calling*) y redactar texto a partir de sus resultados.

### Configuración

| Variable (`.env`) | Uso |
|---|---|
| `GEMINI_API_KEY` | API key de Google AI Studio. Si falta, el chatbot responde 503 *Servicio de IA no disponible* y los agentes entregan solo los cálculos |
| `GEMINI_MODEL` | Modelo a usar (por defecto `gemini-3.5-flash-lite`); se puede cambiar por otro con capa gratuita sin tocar el código |

### Cómo funciona

```
Usuario ──► ChatbotController ──► ChatbotService ──► MotorConversacional ◄──► GeminiClienteLlm ──► API Gemini
                                                           │  (el modelo pide funciones)
                                                           ▼
                                   HerramientasChatbot ──► DashboardService, InventarioService,
                                                           OrdenCompraService, AgenteComercial, AgenteInventario
```

1. `MotorConversacional` envía la pregunta, las instrucciones y la lista de funciones disponibles.
2. Si el modelo pide una función (`functionCall`), el backend la ejecuta con los servicios del ERP y le devuelve el resultado (`functionResponse`). Los errores de negocio se le devuelven como texto para que los explique.
3. Se repite hasta que el modelo responde con texto (máximo `ia.maximo-iteraciones`).

Las funciones respetan los mismos permisos de la API. Según los requisitos, el chatbot y el agente comercial son del gerente general; el agente de inventario y sus borradores de orden también los usa el encargado de compras, que es quien aprueba esas órdenes. El administrador de sucursal y el cajero no tienen acceso al módulo de IA.

### Chatbot (`POST /api/chat`)

| Función | Qué consulta |
|---|---|
| `listar_sucursales_y_categorias` | Ids de sucursales y categorías para traducir nombres |
| `consultar_kpis` | Los 6 KPI del dashboard con meta e interpretación |
| `resumen_ventas` | Ventas por sucursal, categoría, periodo y top 10 de productos |
| `tendencias_productos` | Productos en alza o en baja frente al periodo anterior |
| `productos_riesgo_agotamiento` | Inventario por debajo del stock mínimo |
| `buscar_inventario` | Existencias de un producto por nombre o código |
| `ordenes_compra` | Órdenes por estado (pedidos pendientes = PENDIENTE y APROBADA) |
| `recomendar_reposicion` | Priorización del agente de inventario |

Si las funciones no devuelven datos suficientes, el chatbot responde explícitamente *"No dispongo de información suficiente en el sistema…"* (RF-13).

### Agentes

| | Agente 1: analista de inventario | Agente 2: analista comercial |
|---|---|---|
| Endpoint | `POST /api/agentes/inventario` | `POST /api/agentes/comercial` |
| Consulta | Inventario bajo el mínimo, KPI-4 de baja rotación | Ventas confirmadas del periodo y del periodo anterior |
| Calcula | Puntaje de prioridad (0-100) y cantidad sugerida | Crecimiento, ticket promedio, margen, variación por sucursal y tendencia por producto |
| IA | Explica prioridades y siguiente paso | Redacta hallazgos y acciones comerciales |
| Acción | Crea órdenes borrador PENDIENTES (`/ordenes-borrador`) | — |

**Interacción entre agentes (RF-16):** antes de priorizar, el agente de inventario le pide al agente comercial la tendencia de ventas de cada producto (últimos 30 días frente a los 30 anteriores). Un producto con ventas en alza sube de prioridad y su cantidad sugerida aumenta un 20 %; uno con ventas en baja solo se repone hasta el mínimo. La respuesta incluye el bloque `interaccion` y la bitácora registra `CONSULTA_ENTRE_AGENTES`.

**Criterios del agente de inventario** (también vienen en la respuesta, campo `criterios`):

- Puntaje = agotado (35) + déficit frente al mínimo (hasta 35) + tendencia de ventas (alza 30, nuevo 25, estable 20, baja 10, sin ventas 0).
- Prioridad ALTA ≥ 75, MEDIA ≥ 35, BAJA < 35.
- Cantidad sugerida = stock mínimo × `business.reposicion.factor-stock-minimo` − stock actual (misma regla de las alertas), ajustada por la tendencia.

**Supervisión humana (RF-17):** ningún agente compra. `POST /api/agentes/inventario/ordenes-borrador` crea órdenes en estado PENDIENTE con origen AGENTE, una por proveedor y sucursal, que se aprueban con `PATCH /api/ordenes-compra/{id}/aprobar`.

### Transparencia, errores y trazabilidad

- Toda respuesta de IA trae `etiqueta: "Generado por IA – requiere validación"` (RNF-11) y el modelo usado.
- Si Gemini falla o no hay API key, el chatbot responde HTTP 503 con el código `IA_NO_DISPONIBLE` y el mensaje *Servicio de IA no disponible* (RNF-08). Los agentes devuelven igualmente sus cálculos con `analisis.iaDisponible = false`.
- Cada consulta del chatbot y cada ejecución de un agente queda en la bitácora con tipo `AGENTE`: usuario, acción, funciones usadas y resultado (RF-24).
- La API key solo se lee de `.env` y viaja en un encabezado HTTP, nunca en la URL ni en los logs.

### Ejemplos para el frontend

```http
POST /api/chat
{ "mensaje": "¿Qué productos presentan riesgo de agotamiento?",
  "historial": [ { "rol": "usuario", "texto": "..." }, { "rol": "asistente", "texto": "..." } ] }
```

```json
{ "respuesta": "En Laureles hay 3 productos por debajo del mínimo: ...",
  "etiqueta": "Generado por IA – requiere validación",
  "herramientasUsadas": ["listar_sucursales_y_categorias", "productos_riesgo_agotamiento"],
  "modelo": "gemini-3.5-flash-lite",
  "generadoEn": "2026-12-02T21:30:00" }
```

```http
POST /api/agentes/inventario        { "sucursalId": 1 }          (cuerpo opcional)
POST /api/agentes/comercial         { "fechaInicio": "2026-11-01", "fechaFin": "2026-11-30", "sucursalId": 1 }
POST /api/agentes/inventario/ordenes-borrador
     { "items": [ { "productoId": 12, "sucursalId": 1, "cantidad": 40 } ] }
```

Los agentes devuelven los datos calculados (`recomendaciones`, `productosEnAlza`, `ventasPorSucursal`, …), los `criterios` y un bloque `analisis` con `texto`, `iaDisponible`, `etiqueta` y `modelo`.

## Formato de errores

```json
{
  "fecha": "2026-12-02T13:39:13",
  "estado": 409,
  "codigo": "STOCK_INSUFICIENTE",
  "mensaje": "Stock insuficiente para 'Queso campesino 500 g': disponible 58, solicitado 59",
  "ruta": "/api/ventas",
  "errores": []
}
```

## Seguridad y privacidad

- Las credenciales y la clave JWT se leen de variables de entorno (`.env`, ignorado por Git).
- Las contraseñas se guardan con BCrypt.
- Las respuestas de error no incluyen trazas técnicas.
- La API key de Gemini se lee de `.env` y no se registra en los logs; el modelo solo accede a los datos mediante funciones de consulta.
- Todos los datos son ficticios y se generan con la migración `V2__datos_demo.sql`.
