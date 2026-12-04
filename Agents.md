
## Overview
Aplicación Java de consola conectada mediante JDBC a la base de datos del jardín botánico.

## Tech Stack
- **Language:** Java (Maven / Gradle estándar en `src/main/java/`)
- **Data Access:** JDBC puro (`java.sql.*`) con el conector configurado en `pom.xml` / `build.gradle`.

## Key Paths (Read ONLY when needed)
- `pom.xml` (o `build.gradle`) -> Driver JDBC y dependencias.
- `src/main/java/es/iesluisbraille/accesodatos/Arbol.java` -> Modelo de entidad reutilizable (`Arbol`).
- `src/main/java/es/iesluisbraille/accesodatos/jardin/` -> Paquetes de cada bloque práctico (ej. `bloque03/`).
*(Ignora `target/`, `build/`, `.git/`, `.idea/`, `.vscode/` y scripts SQL de carga).*

## Strict Rules & Constraints
- **Scope:** Crea o edita únicamente los archivos solicitados; nunca modifiques `Arbol.java` ni crees modelos duplicados.
- **Database Integrity:** Solo operaciones de lectura (`SELECT`). Prohibido crear, alterar o modificar tablas o datos existentes.
- **SQL First:** Resuelve filtros, `JOIN`, `GROUP BY`, `HAVING`, subconsultas, ordenaciones y límites en SQL, nunca iterando en Java.
- **Resource Management:** Usa siempre `try-with-resources` para cerrar `Connection`, `Statement`/`PreparedStatement` y `ResultSet`, capturando `SQLException`.
- **CLI Arguments:** Nunca hardcodees credenciales o URLs; recíbelas por `String[] args`. Si faltan argumentos, muestra la sintaxis de uso y termina de forma controlada.
- **Style:** Código Java limpio, directo y sin menús interactivos salvo que se pidan explícitamente.