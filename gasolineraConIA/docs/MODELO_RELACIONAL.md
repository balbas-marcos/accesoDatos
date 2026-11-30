# Modelo relacional y diccionario de datos (Fase 1)

Este documento describe el esquema relacional de la base de datos `gasolinera_tienda` tal como está definido en `sql/01_esquema.sql`, y el comportamiento de los triggers de `sql/02_triggers.sql`. Es el entregable 2 del enunciado: modelo relacional y diccionario de datos, **sin diagrama entidad-relación**.

La fuente de verdad es el SQL. Cuando una decisión necesita explicación se remite a `docs/DECISIONES_DISENO_SQL.md`; cuando el modelo Java no encaja exactamente con una tabla, se indica en el apartado 7 y se resume como discrepancia en el apartado 8. **Este documento no modifica el SQL ni el código Java.**

---

## 1. Introducción y alcance

### 1.1. Base de datos, motor y codificación

- Base de datos: **`gasolinera_tienda`**.
- Gestor: **MySQL 8.0+**; el SQL también se ha redactado para funcionar en MariaDB 10.4 cuando la función lo permite.
- Motor: **`InnoDB`** en todas las tablas, obligatorio para claves foráneas reales y transacciones ACID.
- Codificación: **`utf8mb4`** con colación **`utf8mb4_unicode_ci`**.
- El script `01_esquema.sql` empieza con `DROP DATABASE IF EXISTS gasolinera_tienda` y `CREATE DATABASE`, por lo que se ejecuta sobre un entorno limpio.
- El script `02_triggers.sql` se ejecuta después del esquema y antes de los datos de ejemplo.

Cifras verificadas del esquema:

| Elemento | Cantidad |
|---|---:|
| Tablas | 23 |
| Columnas | 138 |
| Claves foráneas | 27 |
| Restricciones `UNIQUE` | 27 (22 simples y 5 compuestas) |
| Restricciones `CHECK` | 25 |
| Triggers | 3 |

### 1.2. Por qué no hay diagrama E-R

El enunciado lo prohíbe expresamente:

> «**No se pide un diagrama entidad-relación.**» (apartado del relato)
>
> «**No elaboréis un diagrama entidad-relación.**» (apartado de entrega)

Por tanto, el modelo se presenta en **notación textual** (apartado 2) y con un **diccionario de datos** (apartado 3), que es el formato que el propio enunciado admite: «Podéis presentarlo mediante una notación textual y tablas de documentación».

### 1.3. Relación con la base heredada `gasolineraSQL` y con CSV/JSON

`gasolineraSQL` y `gasolinera_tienda` son bases independientes:

- **`gasolineraSQL`** es la base heredada de la práctica anterior. La usan `ManejarMySQLCliente`, `ManejarMySQLPago`, los scripts de inicialización de `ManejarMySQL` y el `db.properties` de la Fase 1. Su esquema (`clientes(id, nombre, telefono, fecha, matricula)`, `pagos(id, id_cliente, fecha, importe, litros, combustible)`) no es el de este documento.
- **`gasolinera_tienda`** es la base nueva que crean `sql/01_esquema.sql` y `sql/02_triggers.sql`. Es el objeto de este modelo relacional.
- **CSV y JSON** siguen siendo una alternativa de persistencia independiente para las clases heredadas `Cliente` y `Pago`; no se ven afectados por las tablas de `gasolinera_tienda`.
- La convivencia de las tres alternativas se documenta en `docs/DECISIONES_MODELO_JAVA.md` §13. La Fase 1 mantiene `gasolineraSQL` para los DAOs heredados y reserva `gasolinera_tienda` para el modelo nuevo y los scripts SQL.

---

## 2. Esquema relacional en notación textual

Notación: `PK` = clave primaria; `UQ` = restricción `UNIQUE`; `FK→tabla` = clave foránea; `NULL` = columna opcional; `DEFAULT` = valor por defecto. Todas las FK son `ON DELETE RESTRICT ON UPDATE RESTRICT`.

### 2.1. Estaciones, facturación y surtidores

```text
estaciones(id PK, codigo_interno UQ, nombre_comercial, direccion, telefono, fecha_apertura)
fichas_facturacion(id PK, estacion_id UQ FK→estaciones, codigo_configuracion UQ, serie_tickets, siguiente_numero DEFAULT 1, texto_pie)
surtidores(id PK, estacion_id FK→estaciones, codigo_equipo UQ, numero_visible, tipo_combustible, estado_servicio DEFAULT 'OPERATIVO', UQ(estacion_id, numero_visible))
```

### 2.2. Personal, supervisión y funciones

```text
empleados(id PK, numero_interno UQ, documento_identidad UQ, nombre, telefono, email NULL, fecha_incorporacion, estacion_actual_id FK→estaciones, supervisor_id NULL FK→empleados)
tipos_funcion(id PK, codigo UQ, nombre, descripcion, activo DEFAULT TRUE)
asignaciones_funcion(id PK, empleado_id FK→empleados, tipo_funcion_id FK→tipos_funcion, fecha_inicio, fecha_fin NULL)
detalles_cajero(id PK, asignacion_id UQ FK→asignaciones_funcion, limite_devoluciones)
detalles_expendedor(id PK, asignacion_id UQ FK→asignaciones_funcion, numero_acreditacion UQ, fecha_caducidad)
detalles_responsable_tienda(id PK, asignacion_id UQ FK→asignaciones_funcion, presupuesto_compras)
detalles_jefe_estacion(id PK, asignacion_id UQ FK→asignaciones_funcion, nivel_autorizacion)
```

### 2.3. Clientes y tarjetas de fidelización

```text
clientes(id PK, codigo_cliente UQ, nombre, telefono NULL, email NULL, direccion NULL, matricula NULL UQ)
tarjetas_fidelizacion(id PK, numero_tarjeta UQ, fecha_emision, cliente_id NULL UQ FK→clientes, fecha_asignacion NULL)
```

### 2.4. Productos, proveedores y campañas

```text
productos(id PK, referencia_comercial UQ, descripcion, precio_venta, estado DEFAULT 'ACTIVO', modalidad, formato_envase NULL, precision_pesada NULL)
historial_precios(id PK, producto_id FK→productos, precio_anterior, precio_nuevo, fecha_cambio DEFAULT CURRENT_TIMESTAMP)
proveedores(id PK, codigo_interno UQ, identificacion_fiscal UQ, razon_social, telefono, email NULL, direccion NULL)
acuerdos_suministro(id PK, proveedor_id FK→proveedores, producto_id FK→productos, referencia_proveedor, precio_compra, plazo_entrega_dias, UQ(proveedor_id, producto_id), UQ(proveedor_id, referencia_proveedor))
campanas_promocionales(id PK, codigo_campana UQ, nombre, descripcion, fecha_inicio, fecha_fin)
inscripciones_campana(id PK, campana_id FK→campanas_promocionales, cliente_id FK→clientes, fecha_inscripcion, UQ(campana_id, cliente_id))
```

### 2.5. Ventas, líneas, pagos, devoluciones e incidencias

```text
ventas(id PK, referencia_ticket UQ, estacion_id FK→estaciones, empleado_id FK→empleados, cliente_id NULL FK→clientes, fecha_hora, estado DEFAULT 'PENDIENTE_PAGO', total)
lineas_venta(id PK, venta_id FK→ventas, numero_orden, producto_id FK→productos, cantidad, precio_unitario_aplicado, importe, UQ(venta_id, numero_orden))
pagos(id PK, tipo_operacion DEFAULT 'REPOSTAJE', cliente_id NULL FK→clientes, venta_id NULL FK→ventas, fecha, fecha_hora NULL, importe, medio_pago NULL, litros NULL, combustible NULL)
devoluciones(id PK, linea_venta_id FK→lineas_venta, empleado_id FK→empleados, cantidad, motivo, fecha_hora, importe_reintegrado, apta_reventa)
incidencias(id PK, referencia UQ, estacion_id FK→estaciones, empleado_responsable_id NULL FK→empleados, descripcion, fecha_hora_apertura, estado DEFAULT 'ABIERTA')
```

---

## 3. Diccionario de datos

Cada tabla incluye su finalidad y el detalle exacto de columnas, tipos, obligatoriedad, valor por defecto, claves y restricciones. Los nombres de las restricciones son los del SQL.

### 3.1. `estaciones`

**Finalidad:** registrar cada estación de servicio de la empresa, con su código interno único y sus datos identificativos.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `codigo_interno` | `VARCHAR(20)` | Sí | — | UQ | `uq_estaciones_codigo UNIQUE (codigo_interno)`. |
| `nombre_comercial` | `VARCHAR(100)` | Sí | — | — | No vacío por convención de dominio; el SQL solo exige `NOT NULL`. |
| `direccion` | `VARCHAR(200)` | Sí | — | — | — |
| `telefono` | `VARCHAR(20)` | Sí | — | — | — |
| `fecha_apertura` | `DATE` | Sí | — | — | — |

### 3.2. `fichas_facturacion`

**Finalidad:** configurar la facturación de una estación. La relación es 1:1: cada estación tiene como máximo una ficha y cada ficha pertenece a una estación.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `estacion_id` | `INT` | Sí | — | UQ, FK→`estaciones(id)` | `uq_fichas_estacion UNIQUE (estacion_id)`; `fk_fichas_estacion`. |
| `codigo_configuracion` | `VARCHAR(30)` | Sí | — | UQ | `uq_fichas_codigo UNIQUE (codigo_configuracion)`. |
| `serie_tickets` | `VARCHAR(20)` | Sí | — | — | — |
| `siguiente_numero` | `INT` | Sí | `1` | — | `chk_fichas_siguiente_numero CHECK (siguiente_numero >= 1)`. |
| `texto_pie` | `VARCHAR(255)` | Sí | — | — | — |

### 3.3. `surtidores`

**Finalidad:** inventariar los surtidores de cada estación y su estado operativo.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `estacion_id` | `INT` | Sí | — | FK→`estaciones(id)` | `fk_surtidores_estacion`; forma parte de `uq_surtidores_estacion_num`. |
| `codigo_equipo` | `VARCHAR(30)` | Sí | — | UQ | `uq_surtidores_codigo UNIQUE (codigo_equipo)`. |
| `numero_visible` | `INT` | Sí | — | — | `chk_surtidores_num_visible CHECK (numero_visible > 0)`; `uq_surtidores_estacion_num UNIQUE (estacion_id, numero_visible)`. |
| `tipo_combustible` | `VARCHAR(50)` | Sí | — | — | — |
| `estado_servicio` | `ENUM('OPERATIVO', 'AVERIADO', 'FUERA_DE_SERVICIO')` | Sí | `'OPERATIVO'` | — | Valores cerrados por el `ENUM`. |

### 3.4. `empleados`

**Finalidad:** registrar la identidad y adscripción actual de cada empleado, incluida una posible relación de supervisión.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `numero_interno` | `VARCHAR(20)` | Sí | — | UQ | `uq_empleados_numero UNIQUE (numero_interno)`. |
| `documento_identidad` | `VARCHAR(20)` | Sí | — | UQ | `uq_empleados_documento UNIQUE (documento_identidad)`. |
| `nombre` | `VARCHAR(120)` | Sí | — | — | — |
| `telefono` | `VARCHAR(20)` | Sí | — | — | — |
| `email` | `VARCHAR(120)` | No | — | — | — |
| `fecha_incorporacion` | `DATE` | Sí | — | — | — |
| `estacion_actual_id` | `INT` | Sí | — | FK→`estaciones(id)` | `fk_empleados_estacion`. |
| `supervisor_id` | `INT` | No | — | FK→`empleados(id)` | `fk_empleados_supervisor`; la auto-supervisión directa se rechaza con los triggers del apartado 6. |

### 3.5. `tipos_funcion`

**Finalidad:** catálogo extensible de funciones que puede ejercer el personal (cajero, expendedor, responsable de tienda, jefe de estación, etc.).

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `codigo` | `VARCHAR(30)` | Sí | — | UQ | `uq_tipos_funcion_codigo UNIQUE (codigo)`. |
| `nombre` | `VARCHAR(80)` | Sí | — | — | — |
| `descripcion` | `VARCHAR(255)` | Sí | — | — | — |
| `activo` | `BOOLEAN` | Sí | `TRUE` | — | — |

### 3.6. `asignaciones_funcion`

**Finalidad:** periodos en los que un empleado ejerce una función concreta. Un empleado puede tener varias funciones, periodos solapados con funciones distintas y periodos cerrados.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `empleado_id` | `INT` | Sí | — | FK→`empleados(id)` | `fk_asignaciones_empleado`. |
| `tipo_funcion_id` | `INT` | Sí | — | FK→`tipos_funcion(id)` | `fk_asignaciones_tipo`. |
| `fecha_inicio` | `DATE` | Sí | — | — | — |
| `fecha_fin` | `DATE` | No | — | — | `chk_asignaciones_fechas CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio)`. |

### 3.7. `detalles_cajero`

**Finalidad:** condiciones específicas de una asignación de cajero. La relación con `asignaciones_funcion` es 1:1.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `asignacion_id` | `INT` | Sí | — | UQ, FK→`asignaciones_funcion(id)` | `uq_det_cajero_asignacion UNIQUE (asignacion_id)`; `fk_det_cajero_asignacion`. |
| `limite_devoluciones` | `DECIMAL(10, 2)` | Sí | — | — | `chk_det_cajero_limite CHECK (limite_devoluciones >= 0)`. |

### 3.8. `detalles_expendedor`

**Finalidad:** condiciones específicas de una asignación de expendedor, con su acreditación y caducidad.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `asignacion_id` | `INT` | Sí | — | UQ, FK→`asignaciones_funcion(id)` | `uq_det_expendedor_asignacion UNIQUE (asignacion_id)`; `fk_det_expendedor_asignacion`. |
| `numero_acreditacion` | `VARCHAR(40)` | Sí | — | UQ | `uq_det_expendedor_acreditacion UNIQUE (numero_acreditacion)`. |
| `fecha_caducidad` | `DATE` | Sí | — | — | — |

### 3.9. `detalles_responsable_tienda`

**Finalidad:** condiciones específicas de una asignación de responsable de tienda.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `asignacion_id` | `INT` | Sí | — | UQ, FK→`asignaciones_funcion(id)` | `uq_det_resp_tienda_asignacion UNIQUE (asignacion_id)`; `fk_det_resp_tienda_asignacion`. |
| `presupuesto_compras` | `DECIMAL(10, 2)` | Sí | — | — | `chk_det_resp_tienda_presupuesto CHECK (presupuesto_compras >= 0)`. |

### 3.10. `detalles_jefe_estacion`

**Finalidad:** condiciones específicas de una asignación de jefe de estación.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `asignacion_id` | `INT` | Sí | — | UQ, FK→`asignaciones_funcion(id)` | `uq_det_jefe_asignacion UNIQUE (asignacion_id)`; `fk_det_jefe_asignacion`. |
| `nivel_autorizacion` | `INT` | Sí | — | — | `chk_det_jefe_nivel CHECK (nivel_autorizacion >= 1)`. |

### 3.11. `clientes`

**Finalidad:** clientes de tienda y fidelización. Integra el cliente heredado de repostaje conservando `matricula`, pero la tabla nueva no guarda `fecha` y añade código, email y dirección.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `codigo_cliente` | `VARCHAR(20)` | Sí | — | UQ | `uq_clientes_codigo UNIQUE (codigo_cliente)`. |
| `nombre` | `VARCHAR(100)` | Sí | — | — | — |
| `telefono` | `VARCHAR(20)` | No | — | — | Forma parte de `chk_clientes_contacto`. |
| `email` | `VARCHAR(120)` | No | — | — | Forma parte de `chk_clientes_contacto`. |
| `direccion` | `VARCHAR(200)` | No | — | — | — |
| `matricula` | `VARCHAR(20)` | No | — | UQ | `uq_clientes_matricula UNIQUE (matricula)`; los `NULL` múltiples no violan la unicidad en MySQL. |

Restricción de tabla: `chk_clientes_contacto CHECK (telefono IS NOT NULL OR email IS NOT NULL)`. Exige al menos un medio de contacto, sin obligar a rellenar ambos.

### 3.12. `tarjetas_fidelizacion`

**Finalidad:** tarjetas de fidelización, asignadas como máximo a un cliente y con posibilidad de existir sin titular.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `numero_tarjeta` | `VARCHAR(30)` | Sí | — | UQ | `uq_tarjetas_numero UNIQUE (numero_tarjeta)`. |
| `fecha_emision` | `DATE` | Sí | — | — | — |
| `cliente_id` | `INT` | No | — | UQ, FK→`clientes(id)` | `uq_tarjetas_cliente UNIQUE (cliente_id)`; `fk_tarjetas_cliente`. |
| `fecha_asignacion` | `DATE` | No | — | — | Forma parte de `chk_tarjetas_asignacion`. |

Restricción de tabla: `chk_tarjetas_asignacion CHECK ((cliente_id IS NULL AND fecha_asignacion IS NULL) OR (cliente_id IS NOT NULL AND fecha_asignacion IS NOT NULL AND fecha_asignacion >= fecha_emision))`.

### 3.13. `productos`

**Finalidad:** catálogo único de productos envasados y a granel. El discriminador `modalidad` decide qué columnas específicas son obligatorias.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `referencia_comercial` | `VARCHAR(30)` | Sí | — | UQ | `uq_productos_referencia UNIQUE (referencia_comercial)`. |
| `descripcion` | `VARCHAR(200)` | Sí | — | — | — |
| `precio_venta` | `DECIMAL(10, 2)` | Sí | — | — | `chk_productos_precio CHECK (precio_venta > 0)`. |
| `estado` | `ENUM('ACTIVO', 'RETIRADO')` | Sí | `'ACTIVO'` | — | Valores cerrados por el `ENUM`. |
| `modalidad` | `ENUM('ENVASADO', 'GRANEL')` | Sí | — | — | Forma parte de `chk_productos_modalidad`. |
| `formato_envase` | `VARCHAR(60)` | No | — | — | Obligatorio si `modalidad = 'ENVASADO'`; debe ser `NULL` si es `GRANEL`. |
| `precision_pesada` | `DECIMAL(6, 3)` | No | — | — | Obligatoria y `> 0` si `modalidad = 'GRANEL'`; debe ser `NULL` si es `ENVASADO`. |

Restricción de tabla: `chk_productos_modalidad CHECK ((modalidad = 'ENVASADO' AND formato_envase IS NOT NULL AND precision_pesada IS NULL) OR (modalidad = 'GRANEL' AND precision_pesada IS NOT NULL AND precision_pesada > 0 AND formato_envase IS NULL))`.

### 3.14. `historial_precios`

**Finalidad:** histórico inmutable de cambios reales de precio. Lo alimenta el trigger `trg_productos_cambio_precio`; no se inserta a mano en el flujo normal.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `producto_id` | `INT` | Sí | — | FK→`productos(id)` | `fk_hist_precios_producto`. |
| `precio_anterior` | `DECIMAL(10, 2)` | Sí | — | — | `chk_hist_precio_anterior CHECK (precio_anterior > 0)`. |
| `precio_nuevo` | `DECIMAL(10, 2)` | Sí | — | — | `chk_hist_precio_nuevo CHECK (precio_nuevo > 0)`. |
| `fecha_cambio` | `DATETIME` | Sí | `CURRENT_TIMESTAMP` | — | El trigger inserta `NOW()`. |

Restricción de tabla: `chk_hist_precio_distinto CHECK (precio_anterior <> precio_nuevo)`.

### 3.15. `proveedores`

**Finalidad:** catálogo de proveedores con dos identificadores de negocio únicos: código interno y NIF/identificación fiscal.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `codigo_interno` | `VARCHAR(20)` | Sí | — | UQ | `uq_proveedores_codigo UNIQUE (codigo_interno)`. |
| `identificacion_fiscal` | `VARCHAR(20)` | Sí | — | UQ | `uq_proveedores_nif UNIQUE (identificacion_fiscal)`. |
| `razon_social` | `VARCHAR(150)` | Sí | — | — | — |
| `telefono` | `VARCHAR(20)` | Sí | — | — | — |
| `email` | `VARCHAR(120)` | No | — | — | — |
| `direccion` | `VARCHAR(200)` | No | — | — | — |

### 3.16. `acuerdos_suministro`

**Finalidad:** acuerdo entre un proveedor y un producto, con referencia del proveedor, precio de compra y plazo de entrega.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `proveedor_id` | `INT` | Sí | — | FK→`proveedores(id)` | `fk_acuerdos_proveedor`; forma parte de dos `UNIQUE` compuestas. |
| `producto_id` | `INT` | Sí | — | FK→`productos(id)` | `fk_acuerdos_producto`; forma parte de `uq_acuerdos_prov_prod`. |
| `referencia_proveedor` | `VARCHAR(40)` | Sí | — | — | Forma parte de `uq_acuerdos_prov_ref`. |
| `precio_compra` | `DECIMAL(10, 2)` | Sí | — | — | `chk_acuerdos_precio CHECK (precio_compra > 0)`. |
| `plazo_entrega_dias` | `INT` | Sí | — | — | `chk_acuerdos_plazo CHECK (plazo_entrega_dias >= 0)`. |

Restricciones de tabla: `uq_acuerdos_prov_prod UNIQUE (proveedor_id, producto_id)` y `uq_acuerdos_prov_ref UNIQUE (proveedor_id, referencia_proveedor)`.

### 3.17. `campanas_promocionales`

**Finalidad:** campañas comerciales con vigencia temporal.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `codigo_campana` | `VARCHAR(20)` | Sí | — | UQ | `uq_campanas_codigo UNIQUE (codigo_campana)`. |
| `nombre` | `VARCHAR(120)` | Sí | — | — | — |
| `descripcion` | `TEXT` | Sí | — | — | — |
| `fecha_inicio` | `DATE` | Sí | — | — | — |
| `fecha_fin` | `DATE` | Sí | — | — | `chk_campanas_fechas CHECK (fecha_fin >= fecha_inicio)`. |

### 3.18. `inscripciones_campana`

**Finalidad:** inscripción de un cliente en una campaña, sin duplicados.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `campana_id` | `INT` | Sí | — | FK→`campanas_promocionales(id)` | `fk_inscripciones_campana`; forma parte de `uq_inscripciones_camp_cli`. |
| `cliente_id` | `INT` | Sí | — | FK→`clientes(id)` | `fk_inscripciones_cliente`; forma parte de `uq_inscripciones_camp_cli`. |
| `fecha_inscripcion` | `DATE` | Sí | — | — | — |

Restricción de tabla: `uq_inscripciones_camp_cli UNIQUE (campana_id, cliente_id)`.

### 3.19. `ventas`

**Finalidad:** cabecera de cada venta de tienda, con su ticket, estación, empleado, cliente opcional, estado y total.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `referencia_ticket` | `VARCHAR(30)` | Sí | — | UQ | `uq_ventas_referencia UNIQUE (referencia_ticket)`. |
| `estacion_id` | `INT` | Sí | — | FK→`estaciones(id)` | `fk_ventas_estacion`. |
| `empleado_id` | `INT` | Sí | — | FK→`empleados(id)` | `fk_ventas_empleado`. |
| `cliente_id` | `INT` | No | — | FK→`clientes(id)` | `fk_ventas_cliente`; permite ventas anónimas. |
| `fecha_hora` | `DATETIME` | Sí | — | — | — |
| `estado` | `ENUM('PENDIENTE_PAGO', 'PAGADA', 'ANULADA')` | Sí | `'PENDIENTE_PAGO'` | — | Valores cerrados por el `ENUM`. |
| `total` | `DECIMAL(10, 2)` | Sí | — | — | `chk_ventas_total CHECK (total > 0)`. |

### 3.20. `lineas_venta`

**Finalidad:** líneas de detalle de una venta. Conservan el precio aplicado y el importe calculado en el momento de la operación.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `venta_id` | `INT` | Sí | — | FK→`ventas(id)` | `fk_lineas_venta`; forma parte de `uq_lineas_venta_orden`. |
| `numero_orden` | `INT` | Sí | — | — | `chk_lineas_orden CHECK (numero_orden >= 1)`; `uq_lineas_venta_orden UNIQUE (venta_id, numero_orden)`. |
| `producto_id` | `INT` | Sí | — | FK→`productos(id)` | `fk_lineas_producto`. |
| `cantidad` | `DECIMAL(10, 3)` | Sí | — | — | `chk_lineas_cantidad CHECK (cantidad > 0)`. |
| `precio_unitario_aplicado` | `DECIMAL(10, 2)` | Sí | — | — | `chk_lineas_precio CHECK (precio_unitario_aplicado > 0)`. |
| `importe` | `DECIMAL(10, 2)` | Sí | — | — | `chk_lineas_importe CHECK (importe > 0)`. |

### 3.21. `pagos`

**Finalidad:** cobros de repostaje y de tienda. El discriminador `tipo_operacion` separa los registros heredados de repostaje de los nuevos cobros de tienda mediante un `CHECK` de coherencia.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `tipo_operacion` | `ENUM('REPOSTAJE', 'TIENDA')` | Sí | `'REPOSTAJE'` | — | Forma parte de `chk_pagos_tipo_coherencia`. |
| `cliente_id` | `INT` | No | — | FK→`clientes(id)` | `fk_pagos_cliente`; obligatorio en `REPOSTAJE`, opcional en `TIENDA`. |
| `venta_id` | `INT` | No | — | FK→`ventas(id)` | `fk_pagos_venta`; obligatorio en `TIENDA`, `NULL` en `REPOSTAJE`. |
| `fecha` | `DATE` | Sí | — | — | Obligatoria en ambos tipos; en `TIENDA` se conserva además de `fecha_hora`. |
| `fecha_hora` | `DATETIME` | No | — | — | Obligatoria en `TIENDA`, `NULL` en `REPOSTAJE`. |
| `importe` | `DECIMAL(10, 2)` | Sí | — | — | `chk_pagos_importe CHECK (importe > 0)`. |
| `medio_pago` | `ENUM('EFECTIVO', 'TARJETA', 'OTRO')` | No | — | — | Obligatorio en `TIENDA`, `NULL` en `REPOSTAJE`. |
| `litros` | `DECIMAL(10, 3)` | No | — | — | Obligatorio y `> 0` en `REPOSTAJE`, `NULL` en `TIENDA`. |
| `combustible` | `VARCHAR(50)` | No | — | — | Obligatorio en `REPOSTAJE`, `NULL` en `TIENDA`. |

Restricción de tabla: `chk_pagos_tipo_coherencia CHECK ((tipo_operacion = 'REPOSTAJE' AND venta_id IS NULL AND cliente_id IS NOT NULL AND litros IS NOT NULL AND litros > 0 AND combustible IS NOT NULL AND fecha_hora IS NULL AND medio_pago IS NULL) OR (tipo_operacion = 'TIENDA' AND venta_id IS NOT NULL AND fecha_hora IS NOT NULL AND medio_pago IS NOT NULL AND litros IS NULL AND combustible IS NULL))`.

### 3.22. `devoluciones`

**Finalidad:** devoluciones parciales o totales sobre una línea de venta, con importe reintegrado y aptitud para reventa. No modifican la línea original.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `linea_venta_id` | `INT` | Sí | — | FK→`lineas_venta(id)` | `fk_devoluciones_linea`. |
| `empleado_id` | `INT` | Sí | — | FK→`empleados(id)` | `fk_devoluciones_empleado`. |
| `cantidad` | `DECIMAL(10, 3)` | Sí | — | — | `chk_devoluciones_cantidad CHECK (cantidad > 0)`. |
| `motivo` | `VARCHAR(255)` | Sí | — | — | — |
| `fecha_hora` | `DATETIME` | Sí | — | — | — |
| `importe_reintegrado` | `DECIMAL(10, 2)` | Sí | — | — | `chk_devoluciones_importe CHECK (importe_reintegrado > 0)`. |
| `apta_reventa` | `BOOLEAN` | Sí | — | — | — |

### 3.23. `incidencias`

**Finalidad:** incidencias abiertas en una estación, con responsable opcional y estado de resolución.

| Columna | Tipo | Obligatoria | Valor por defecto | Clave | Restricciones / CHECK |
|---|---|---|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Sí | — | PK | Identidad técnica. |
| `referencia` | `VARCHAR(30)` | Sí | — | UQ | `uq_incidencias_referencia UNIQUE (referencia)`. |
| `estacion_id` | `INT` | Sí | — | FK→`estaciones(id)` | `fk_incidencias_estacion`. |
| `empleado_responsable_id` | `INT` | No | — | FK→`empleados(id)` | `fk_incidencias_empleado`. |
| `descripcion` | `TEXT` | Sí | — | — | — |
| `fecha_hora_apertura` | `DATETIME` | Sí | — | — | — |
| `estado` | `ENUM('ABIERTA', 'EN_CURSO', 'RESUELTA', 'CERRADA')` | Sí | `'ABIERTA'` | — | Valores cerrados por el `ENUM`. |

---

## 4. Claves foráneas

Todas las claves foráneas usan `ON DELETE RESTRICT ON UPDATE RESTRICT`. El motivo general es triple:

1. **Trazabilidad histórica:** no se puede borrar una estación, empleado, producto o línea con registros relacionados.
2. **Identidad técnica inmutable:** las FK apuntan a `id AUTO_INCREMENT`, que no debe cambiar; `CASCADE` ocultaría errores.
3. **Compatibilidad con `CHECK`:** `RESTRICT` evita las limitaciones de MySQL 8.0 sobre `CHECK` en columnas con acciones referenciales `SET NULL` o `CASCADE`.

| Origen | Destino | ON DELETE | ON UPDATE | Motivo |
|---|---|---|---|---|
| `fichas_facturacion.estacion_id` | `estaciones.id` | `RESTRICT` | `RESTRICT` | Una ficha no puede quedar sin estación ni compartirse; impide borrar una estación con ficha. |
| `surtidores.estacion_id` | `estaciones.id` | `RESTRICT` | `RESTRICT` | Los surtidores pertenecen a una estación; no se borra la estación mientras existan. |
| `empleados.estacion_actual_id` | `estaciones.id` | `RESTRICT` | `RESTRICT` | La adscripción actual debe apuntar a una estación existente. |
| `empleados.supervisor_id` | `empleados.id` | `RESTRICT` | `RESTRICT` | La supervisión referencia a otro empleado; no se borra un supervisor referenciado. |
| `asignaciones_funcion.empleado_id` | `empleados.id` | `RESTRICT` | `RESTRICT` | Conserva el histórico de funciones del empleado. |
| `asignaciones_funcion.tipo_funcion_id` | `tipos_funcion.id` | `RESTRICT` | `RESTRICT` | No se borra un tipo de función que tenga asignaciones. |
| `detalles_cajero.asignacion_id` | `asignaciones_funcion.id` | `RESTRICT` | `RESTRICT` | El detalle 1:1 no puede quedar huérfano. |
| `detalles_expendedor.asignacion_id` | `asignaciones_funcion.id` | `RESTRICT` | `RESTRICT` | El detalle 1:1 no puede quedar huérfano. |
| `detalles_responsable_tienda.asignacion_id` | `asignaciones_funcion.id` | `RESTRICT` | `RESTRICT` | El detalle 1:1 no puede quedar huérfano. |
| `detalles_jefe_estacion.asignacion_id` | `asignaciones_funcion.id` | `RESTRICT` | `RESTRICT` | El detalle 1:1 no puede quedar huérfano. |
| `tarjetas_fidelizacion.cliente_id` | `clientes.id` | `RESTRICT` | `RESTRICT` | Una tarjeta asignada no puede perder su titular por un borrado. |
| `historial_precios.producto_id` | `productos.id` | `RESTRICT` | `RESTRICT` | El histórico debe conservar el producto aunque se retire. |
| `acuerdos_suministro.proveedor_id` | `proveedores.id` | `RESTRICT` | `RESTRICT` | No se borra un proveedor con acuerdos. |
| `acuerdos_suministro.producto_id` | `productos.id` | `RESTRICT` | `RESTRICT` | No se borra un producto con acuerdos de suministro. |
| `inscripciones_campana.campana_id` | `campanas_promocionales.id` | `RESTRICT` | `RESTRICT` | Conserva las inscripciones de la campaña. |
| `inscripciones_campana.cliente_id` | `clientes.id` | `RESTRICT` | `RESTRICT` | Conserva las campañas en las que participó el cliente. |
| `ventas.estacion_id` | `estaciones.id` | `RESTRICT` | `RESTRICT` | La venta conserva la estación donde se realizó. |
| `ventas.empleado_id` | `empleados.id` | `RESTRICT` | `RESTRICT` | La venta conserva el empleado que la atendió. |
| `ventas.cliente_id` | `clientes.id` | `RESTRICT` | `RESTRICT` | Si la venta tiene cliente, este no puede borrarse. |
| `lineas_venta.venta_id` | `ventas.id` | `RESTRICT` | `RESTRICT` | No se borra una venta con líneas. |
| `lineas_venta.producto_id` | `productos.id` | `RESTRICT` | `RESTRICT` | La línea conserva el producto vendido. |
| `pagos.cliente_id` | `clientes.id` | `RESTRICT` | `RESTRICT` | Conserva el cliente del pago de repostaje. |
| `pagos.venta_id` | `ventas.id` | `RESTRICT` | `RESTRICT` | Conserva la venta del pago de tienda. |
| `devoluciones.linea_venta_id` | `lineas_venta.id` | `RESTRICT` | `RESTRICT` | La devolución debe poder auditarse contra su línea original. |
| `devoluciones.empleado_id` | `empleados.id` | `RESTRICT` | `RESTRICT` | Conserva el empleado que autorizó la devolución. |
| `incidencias.estacion_id` | `estaciones.id` | `RESTRICT` | `RESTRICT` | La incidencia conserva la estación donde se abrió. |
| `incidencias.empleado_responsable_id` | `empleados.id` | `RESTRICT` | `RESTRICT` | Conserva el responsable si estaba asignado. |

---

## 5. Unicidad

La identidad técnica (`id`) es única por definición en todas las tablas. Las restricciones `UNIQUE` protegen las referencias de negocio y las combinaciones que no deben repetirse.

### 5.1. Restricciones `UNIQUE` simples (22)

| Restricción | Tabla y columna | Regla del caso que protege |
|---|---|---|
| `uq_estaciones_codigo` | `estaciones.codigo_interno` | No puede haber dos estaciones con el mismo código interno. |
| `uq_fichas_estacion` | `fichas_facturacion.estacion_id` | Cada estación tiene como máximo una ficha de facturación (1:1). |
| `uq_fichas_codigo` | `fichas_facturacion.codigo_configuracion` | El código de configuración de facturación es único. |
| `uq_surtidores_codigo` | `surtidores.codigo_equipo` | El código de equipo es único en toda la empresa. |
| `uq_empleados_numero` | `empleados.numero_interno` | El número interno de empleado es único. |
| `uq_empleados_documento` | `empleados.documento_identidad` | El documento de identidad no se repite entre empleados. |
| `uq_tipos_funcion_codigo` | `tipos_funcion.codigo` | El código de función es único en el catálogo. |
| `uq_det_cajero_asignacion` | `detalles_cajero.asignacion_id` | Una asignación de cajero tiene como máximo un detalle (1:1). |
| `uq_det_expendedor_asignacion` | `detalles_expendedor.asignacion_id` | Una asignación de expendedor tiene como máximo un detalle (1:1). |
| `uq_det_expendedor_acreditacion` | `detalles_expendedor.numero_acreditacion` | El número de acreditación es único. |
| `uq_det_resp_tienda_asignacion` | `detalles_responsable_tienda.asignacion_id` | Una asignación de responsable tiene como máximo un detalle (1:1). |
| `uq_det_jefe_asignacion` | `detalles_jefe_estacion.asignacion_id` | Una asignación de jefe tiene como máximo un detalle (1:1). |
| `uq_clientes_codigo` | `clientes.codigo_cliente` | El código de cliente es único. |
| `uq_clientes_matricula` | `clientes.matricula` | Una matrícula no puede pertenecer a dos clientes; los `NULL` múltiples sí se permiten. |
| `uq_tarjetas_numero` | `tarjetas_fidelizacion.numero_tarjeta` | El número de tarjeta es único. |
| `uq_tarjetas_cliente` | `tarjetas_fidelizacion.cliente_id` | Un cliente tiene como máximo una tarjeta asignada; varias tarjetas sin titular (`NULL`) sí se permiten. |
| `uq_productos_referencia` | `productos.referencia_comercial` | La referencia comercial del producto es única. |
| `uq_proveedores_codigo` | `proveedores.codigo_interno` | El código interno del proveedor es único. |
| `uq_proveedores_nif` | `proveedores.identificacion_fiscal` | El NIF/identificación fiscal del proveedor es único. |
| `uq_campanas_codigo` | `campanas_promocionales.codigo_campana` | El código de campaña es único. |
| `uq_ventas_referencia` | `ventas.referencia_ticket` | La referencia del ticket es única. |
| `uq_incidencias_referencia` | `incidencias.referencia` | La referencia de incidencia es única. |

### 5.2. Restricciones `UNIQUE` compuestas (5)

| Restricción | Columnas | Regla del caso que protege |
|---|---|---|
| `uq_surtidores_estacion_num` | `surtidores(estacion_id, numero_visible)` | El número visible de surtidor no se repite dentro de una estación, pero dos estaciones pueden tener el número `1`. |
| `uq_acuerdos_prov_prod` | `acuerdos_suministro(proveedor_id, producto_id)` | Un proveedor no puede tener dos acuerdos para el mismo producto. |
| `uq_acuerdos_prov_ref` | `acuerdos_suministro(proveedor_id, referencia_proveedor)` | Un proveedor no puede asignar la misma referencia interna a dos productos distintos. |
| `uq_inscripciones_camp_cli` | `inscripciones_campana(campana_id, cliente_id)` | Un cliente no puede inscribirse dos veces en la misma campaña. |
| `uq_lineas_venta_orden` | `lineas_venta(venta_id, numero_orden)` | El número de orden no se repite dentro de una venta. |

---

## 6. Triggers

`02_triggers.sql` define tres triggers. Los dos de empleados son auxiliares de integridad; el de productos es el registro automático exigido por el caso.

| Trigger | Tabla | Momento | Qué garantiza |
|---|---|---|---|
| `trg_productos_cambio_precio` | `productos` | `AFTER UPDATE`, `FOR EACH ROW` | Si `OLD.precio_venta <> NEW.precio_venta`, inserta en `historial_precios` el producto, el precio anterior, el precio nuevo y `NOW()`. No se dispara en `INSERT`, ni si se guarda el mismo precio, ni si solo cambian `descripcion` o `estado`. Al ser InnoDB, un `ROLLBACK` revierte el `UPDATE` y la inserción del histórico. |
| `trg_empleados_no_autosup_ins` | `empleados` | `BEFORE INSERT`, `FOR EACH ROW` | Si `NEW.id > 0`, `supervisor_id` no es `NULL` y coincide con `NEW.id`, lanza `SIGNAL SQLSTATE '45000'` con el mensaje «Un empleado no puede ser supervisor de sí mismo.». |
| `trg_empleados_no_autosup_upd` | `empleados` | `BEFORE UPDATE`, `FOR EACH ROW` | Si `supervisor_id` no es `NULL` y coincide con `NEW.id`, lanza el mismo error. |

**Limitación del trigger de inserción:** con `id` autoincremental, en un `INSERT` que no especifica `id`, `NEW.id` vale `0` durante el `BEFORE INSERT`; el trigger no puede comparar `supervisor_id` con el id que MySQL asignará después. La comprobación cubre el caso de `id` explícito y el `UPDATE`, y el modelo Java también rechaza la auto-supervisión directa. Los ciclos indirectos de supervisión quedan pendientes de la Fase 2.

---

## 7. Correspondencia tabla → clase Java

Todas las tablas tienen al menos una clase en `com.gasolinera.model`. Algunas tablas se representan con varias clases y algunas clases heredadas no se corresponden 1:1 con la tabla nueva.

| Tabla | Clase(s) de `model` | Notas |
|---|---|---|
| `estaciones` | `Estacion` | Correspondencia 1:1. |
| `fichas_facturacion` | `FichaFacturacion` | Correspondencia 1:1; la relación 1:1 con estación se refleja en `estacionId`. |
| `surtidores` | `Surtidor` | `estado_servicio` se representa con el enum `EstadoServicio`. |
| `empleados` | `Empleado` | `supervisor_id` se expone como `Optional<Integer>`; la auto-supervisión se valida también en Java. |
| `tipos_funcion` | `TipoFuncion` | Correspondencia 1:1. |
| `asignaciones_funcion` | `AsignacionFuncion` | Contiene un `DetalleFuncion` compuesto; el detalle se modela en las cuatro clases del bloque siguiente. |
| `detalles_cajero` | `DetalleCajero` | `record` de detalle; no lleva `id` ni `asignacion_id` porque se compone dentro de `AsignacionFuncion`. |
| `detalles_expendedor` | `DetalleExpendedor` | `record` de detalle; mismas observaciones que `DetalleCajero`. |
| `detalles_responsable_tienda` | `DetalleResponsableTienda` | `record` de detalle; mismas observaciones que `DetalleCajero`. |
| `detalles_jefe_estacion` | `DetalleJefeEstacion` | `record` de detalle; mismas observaciones que `DetalleCajero`. |
| `clientes` | `ClienteRegistrado` | Es la clase que encaja con las columnas nuevas. `Cliente` es la clase heredada de CSV/JSON y `gasolineraSQL`; no se corresponde 1:1 con esta tabla (véase el apartado 8). |
| `tarjetas_fidelizacion` | `TarjetaFidelizacion` | Correspondencia 1:1; `clienteId` y `fechaAsignacion` son opcionales. |
| `productos` | `Producto`, `ProductoEnvasado`, `ProductoGranel` | Una tabla con discriminador `modalidad` se representa con la jerarquía `sealed`. `estado` usa `EstadoProducto` y `modalidad` usa `Modalidad`. |
| `historial_precios` | `HistorialPrecio` | `record` con los mismos cinco campos; el trigger es quien lo alimenta. |
| `proveedores` | `Proveedor` | Correspondencia 1:1. |
| `acuerdos_suministro` | `AcuerdoSuministro` | Correspondencia 1:1. |
| `campanas_promocionales` | `Campana` | Correspondencia 1:1. |
| `inscripciones_campana` | `InscripcionCampana` | Correspondencia 1:1. |
| `ventas` | `Venta` | `estado` usa `EstadoVenta`; `total` se calcula con las líneas y se persiste en la columna. |
| `lineas_venta` | `LineaVenta` | Guarda el `Producto` y el importe congelado; el `producto_id` se obtiene de la clase. |
| `pagos` | `PagoTienda`, `Pago` | `PagoTienda` representa `tipo_operacion = 'TIENDA'`; `Pago` es la clase heredada que representa `REPOSTAJE`. `medio_pago` usa `MedioPago`. |
| `devoluciones` | `Devolucion` | Correspondencia 1:1; el importe se modela con `Importe`. |
| `incidencias` | `Incidencia` | `estado` usa `EstadoIncidencia`. |

### 7.1. Clases sin tabla propia

| Clase | Por qué no tiene tabla |
|---|---|
| `Importe` | Es un *value object* de dinero (`BigDecimal` con escala 2 y redondeo `HALF_UP`). Se materializa en columnas `DECIMAL(10,2)` de varias tablas, no en una tabla. |
| `DetalleFuncion` | Es la interfaz `sealed` común de los cuatro `record` de detalle. No tiene tabla propia: cada subtipo se guarda en su tabla `detalles_*`. |
| `EstadoIncidencia` | Enum de valores de `incidencias.estado`; se guarda en la columna, no en una tabla. |
| `EstadoProducto` | Enum de valores de `productos.estado`; se guarda en la columna. |
| `EstadoServicio` | Enum de valores de `surtidores.estado_servicio`; se guarda en la columna. |
| `EstadoVenta` | Enum de valores de `ventas.estado`; se guarda en la columna. |
| `MedioPago` | Enum de valores de `pagos.medio_pago`; se guarda en la columna. |
| `Modalidad` | Enum de valores de `productos.modalidad`; se guarda en la columna. |
| `Validaciones` | Ayuda interna *package-private* del paquete `model`; no es una entidad de dominio. |

`Cliente` y `Pago` se relacionan parcialmente con `clientes` y `pagos`, pero no son la clase principal de esas tablas; su correspondencia se explica en el apartado 8.

---

## 8. Discrepancias y observaciones

No se corrige ninguna de estas cuestiones: el SQL y el código Java quedan como están. Se listan para que la decisión se tome de forma consciente.

1. **«Dos tarjetas activas» frente a `UNIQUE(cliente_id)`.** `DECISIONES_DISENO_SQL.md` §2.3 dice que la restricción impide que dos tarjetas **activas** pertenezcan al mismo cliente. La tabla `tarjetas_fidelizacion` no tiene columna de estado y `uq_tarjetas_cliente UNIQUE (cliente_id)` impide **cualquier** segunda tarjeta asignada a ese cliente, esté activa o no. La única excepción son las tarjetas sin titular, porque los `NULL` no colisionan.

2. **`pagos.fecha` en los cobros de tienda.** `DECISIONES_DISENO_SQL.md` §2.5 describe para `TIENDA` los campos `venta_id`, `fecha_hora` y `medio_pago`, pero no menciona `fecha`. En el SQL, `pagos.fecha` es `NOT NULL` para ambos tipos, también para `TIENDA`. No es una contradicción del `CHECK`, sino una omisión de la explicación.

3. **`PagoTienda` no tiene campo `fecha`.** La clase Java solo guarda `fechaHora` (`LocalDateTime`), mientras que `pagos.fecha` es una columna `DATE NOT NULL` independiente. Para persistir un `PagoTienda` habría que derivar `fecha = fechaHora.toLocalDate()`, pero el modelo no expone esa fecha por separado.

4. **`Cliente` heredado no encaja 1:1 con `clientes`.** `Cliente` tiene `ID` (`byte`), `nombre`, `telefono`, `fecha` y `matricula`; la tabla nueva tiene `id INT`, `codigo_cliente`, `nombre`, `telefono`, `email`, `direccion` y `matricula`, pero **no tiene `fecha`**. La clase que corresponde a la tabla es `ClienteRegistrado`. `Cliente` sigue representando el contrato de CSV/JSON y de `gasolineraSQL`.

5. **`Pago` heredado solo cubre la parte `REPOSTAJE`.** `Pago` usa `double` para `importe` y `litros` y no tiene `tipo_operacion`, `venta_id`, `fecha_hora` ni `medio_pago`. Por tanto, solo puede mapearse a filas de `pagos` con `tipo_operacion = 'REPOSTAJE'`. Los cobros `TIENDA` se representan con `PagoTienda`. La diferencia de tipos (`double` frente a `DECIMAL`) es una decisión consciente de compatibilidad con los ficheros y la base heredados.

6. **Los `record` de detalle no llevan `id` ni `asignacion_id`.** Las tablas `detalles_cajero`, `detalles_expendedor`, `detalles_responsable_tienda` y `detalles_jefe_estacion` tienen `id` y `asignacion_id`, pero `DetalleCajero`, `DetalleExpendedor`, `DetalleResponsableTienda` y `DetalleJefeEstacion` solo contienen los atributos propios de la función. El modelo los compone dentro de `AsignacionFuncion`; al persistir hay que generar el `id` de la subtabla y tomar `asignacion_id` de la asignación contenedora.

7. **Alcance real del trigger de auto-supervisión en `INSERT`.** `DECISIONES_DISENO_SQL.md` §2.2 presenta los triggers `BEFORE INSERT`/`BEFORE UPDATE` como garantía de la prohibición de auto-supervisión directa. En un `INSERT` con `id` autoincremental omitido, `NEW.id` vale `0` y el trigger no puede compararlo con el id que se generará después. La comprobación funciona con `id` explícito y en `UPDATE`, y Java también rechaza la auto-supervisión directa; la garantía no es total para el `INSERT` autoincremental.

8. **`Cliente` y `Pago` no aparecen en el diccionario como tablas propias.** No es un error: son clases heredadas de la persistencia CSV/JSON y de `gasolineraSQL`, no entidades de `gasolinera_tienda`. Su correspondencia parcial se documenta en los puntos 4 y 5 y en el apartado 7.
