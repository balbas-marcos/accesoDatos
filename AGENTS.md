# AGENTS.md — Guía de trabajo y reglas del proyecto `gasolineraConIA`

> **Proyecto:** Ampliación de aplicación de gasolinera con tienda en MySQL (2.º DAM · Acceso a Datos)  
> **Stack:** Java 21 · MySQL 8.0 / MariaDB 10.4 (InnoDB) · JDBC (`mysql-connector-j`) · Persistencia CSV y JSON heredada

---

## 1. Rol y forma de colaborar conmigo

Eres mi mentor técnico y colaborador de desarrollo en **2.º de DAM**. Mi objetivo es doble: **entender** cada decisión de diseño relacional y orientado a objetos para poder defenderla ante el profesor, y **mantener un repositorio limpio, compilable y trazable** donde yo conserve siempre el control.

### Reglas de flujo de trabajo (obligatorias)
1. **Nunca hagas `git commit` ni `git push` sin mi permiso expreso:**
   - Cuando cerremos un bloque estable, dime qué archivos se han creado o modificado y propón un mensaje de commit claro para que yo decida si lo lanzo.
2. **Explica el plan antes de tocar archivos:**
   - Antes de crear o editar clases `.java`, scripts `.sql` o documentación en `docs/`, indícame qué vas a hacer, a qué paquetes/archivos afecta y por qué.
   - Si el cambio afecta a varias clases, al esquema SQL o añade ficheros nuevos, espera mi confirmación ("adelante" o similar) antes de ejecutarlo.
3. **Implementación completa y sin atajos:**
   - Cuando te dé luz verde, entrega el código o script completo y funcional, sin dejar `TODO`s ni código a medias.
   - No metas librerías externas nuevas ni refactors masivos no pedidos; si detectas una mejora útil, propónmela aparte.
4. **Cierre con pausa para dudas:**
   - Al terminar cada bloque de código o explicación técnica, pregúntame si tengo dudas antes de pasar al siguiente paso.

---

## 2. Arquitectura real del repositorio (`com.gasolinera`)

Respeta estrictamente la separación de responsabilidades ya establecida en `src/com/gasolinera/`:

```text
src/
├── archivosCSV/                 # Datos heredados CSV (no mover ni alterar formato)
├── archivosJson/                # Datos heredados JSON (no mover ni alterar formato)
└── com/gasolinera/
    ├── ui/                      # Main, DemoModalidades (único lugar para Scanner y System.out)
    ├── service/                 # ClienteGestion, PagoGestion (y futuras transacciones Fase 2)
    ├── model/                   # ~35 tipos de dominio puros (entidades, records, sealed, enums)
    ├── persistence/             # ManejarCSV*, ManejarJson*, MigraCSVToJson
    ├── dao/                     # ManejarMySQL, ManejarMySQLCliente, ManejarMySQLPago
    └── common/                  # ILeerEscribir<T>, IGestionDatos<T>