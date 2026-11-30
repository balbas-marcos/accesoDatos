# CONTEXT.md — Gasolinera (Fase 1 · 2.º DAM · Acceso a Datos)

## 1. Objetivo y compatibilidad
Ampliamos el proyecto Java actual (`Gasolinera`, `Pagos`, persistencia en CSV y JSON, y conexión JDBC preparada) para gestionar tienda y actividad diaria en **MySQL (InnoDB)**.
- **Mantener CSV y JSON** funcionando sin romper datos ni comportamientos previos; justificar cualquier cambio y verificar su impacto.
- **Separación de capas**: dominio Java, lógica de aplicación y persistencia desacoplados.
- **En esta Fase 1 NO se implementan** consultas/CRUD JDBC desde Java, ni gestión detallada de depósitos, mangueras, suministros, repostajes nuevos, motor de descuentos o stock completo.

## 2. Reglas técnicas obligatorias
- **BD (MySQL InnoDB)**: todas las tablas (incluidas intermedias, líneas e históricos) usan **un único entero autoincremental como PK**. Los códigos/referencias de negocio van en columnas con `UNIQUE` (simples o compuestas). Prohibido usar `FOREIGN_KEY_CHECKS = 0` para tapar fallos.
- **Trigger de precios**: registra cambios reales de `precio_venta` en historial solo cuando cambia el precio (`OLD <> NEW`); nunca en `INSERT`, ni al repetir precio o cambiar solo descripción; si la transacción hace `ROLLBACK`, el historial también se revierte.
- **Java**: ~15+ clases de dominio (sin contar DAOs, conexión, excepciones ni tests). Sin SQL ni conexiones dentro del dominio. Tipos precisos (p. ej. `BigDecimal` para dinero/pesadas y enteros para unidades) con redondeo monetario común y validación/cálculo por modalidad.

## 3. Reglas del dominio
- **Estaciones, facturación y surtidores**: código interno único; ficha de facturación 1:1 obligatoria (alta conjunta sin estados incompletos); ≥1 surtidor por estación (código único global, número visible único por estación; no borrar el último).
- **Personal, funciones y supervisión**: número/DNI únicos; conserva identidad y antigüedad ante cambios de estación (ventas pasadas no cambian de estación) o función. Funciones (*cajero*, *expendedor*, *responsable de tienda*, *jefe de estación* + futuras) con fechas y condiciones propias: puede haber empleados sin funciones, con varias a la vez o retomando una función tras terminar un periodo, sin solapar periodos de la misma función en una persona. Supervisión actual opcional (0..1 supervisor, varios subordinados; sin auto-supervisión ni ciclos).
- **Clientes y tarjetas**: compras identificadas y anónimas. Clientes registrados con código único y contacto (documentar qué campos pueden faltar). Tarjetas con número único, fechas de emisión/asignación; 0..1 tarjeta por cliente y tarjetas sin asignar permitidas.
- **Productos y proveedores**: referencia única, precio `> 0`, estado y modalidad fija (*envasado* en unidades enteras positivas y formato; *granel* decimal según precisión de pesada). Proveedores con código/CIF/razón social y acuerdos N:M con productos; todo proveedor y todo producto (incluso retirado) debe tener ≥1 acuerdo (sin altas incompletas ni dejar aislados).
- **Campañas**: código único, `fecha_fin >= fecha_inicio`, inscripción N:M de clientes registrados (sin duplicar inscripción; no exige tarjeta).
- **Ventas, pagos y devoluciones**: venta con ticket único, estación, empleado, cliente opcional y ≥1 línea (carrito vacío no es venta). Línea con número de orden único en el ticket, cantidad, precio unitario congelado e importe. Pagos integrados con `Pagos` sin perder lo anterior; venta pagada cuando la suma de pagos cuadra con el importe. Devoluciones sobre línea de venta pagada (parciales/sucesivas, respetando modalidad, precio original, redondeo sin pasarse del importe y aptitud de reventa; no superan cantidad comprada).
- **Incidencias**: referencia única, estación, apertura, estado y responsable actual opcional (independiente de funciones y supervisión).

## 4. Entregables clave de la Fase 1
- Modelo relacional y diccionario de datos en texto/tablas (**sin diagrama E-R**).
- Scripts en carpeta ordenada: `01_esquema.sql`, `02_triggers.sql`, `03_datos.sql` (≥5 filas en tablas principales y ≥10 líneas de venta) y `04_comprobaciones.sql` (separando/comentando errores provocados).
- Clasificación de reglas: **garantizadas en BD/trigger** vs. **pendientes/control en Fase 2** (altas conjuntas, último surtidor/acuerdo, ciclos de supervisión, solapamiento de funciones, devoluciones acumuladas, cuadre de pagos).
- Código Java compilable con demostración de ambas modalidades y CSV/JSON intactos.
- `README.md` (sin credenciales personales), `AGENTS.md`, `CONTEXT.md`, justificación Java/MySQL, reglas y evidencias, 3 operaciones JDBC futuras y `AUDITORIA_IA.odt`.



## Estado actual de la entrega

- [x] 01_esquema.sql, 02_triggers.sql, 03_datos.sql, 04_comprobaciones.sql (verificados)
- [x] Modelo de dominio Java y DemoModalidades
- [x] docs/DECISIONES_DISENO_SQL.md, DECISIONES_MODELO_JAVA.md, EVIDENCIAS_SQL.md
- [ ] CSV y JSON funcionando de nuevo en Main
- [ ] Credenciales fuera del código (db.properties)
- [ ] docs/MODELO_RELACIONAL.md con diccionario de datos
- [ ] docs/OPERACIONES_JDBC_FUTURAS.md
- [ ] docs/REGISTRO_IA.md y AUDITORIA_IA.odt
- [ ] README.md