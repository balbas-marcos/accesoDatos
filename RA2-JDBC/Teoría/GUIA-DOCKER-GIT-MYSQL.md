# Guía: llevar tu MySQL de casa a clase y de clase a casa (Docker + Git)

Esta guía explica cómo usar `compose.yaml` junto con **Git** para tener el mismo
MySQL y los mismos datos en casa y en clase, sin instalar MySQL en ninguna de
las dos máquinas.

---

## 1. La idea: qué viaja y qué no

| Cosa | ¿Va por Git? | Por qué |
| --- | --- | --- |
| `compose.yaml` | **Sí** | Es la "receta" del contenedor. Así las dos máquinas usan lo mismo. |
| `backup/practica.sql` | **Sí** | Es el volcado de tus datos en texto. Es lo que te llevas y te traes. |
| `mysql-data/` | **No, nunca** | Son los ficheros internos de MySQL. Pesan mucho, pueden corromperse y no son portables. |

La regla de oro:

> La **receta** (`compose.yaml`) y los **datos exportados** (`practica.sql`) viajan por Git.
> La **carpeta de datos** (`mysql-data/`) se queda en cada máquina y se genera sola.

El ciclo es siempre el mismo:

```
   CASA                                        CLASE
   ----                                        -----
1. arranco MySQL                          1. git pull
2. hago cambios                           2. docker compose up -d
3. mysqldump -> backup/practica.sql       3. importo backup/practica.sql
4. git add / commit / push  ───────────▶  4. trabajo / cambios
                                          5. mysqldump -> backup/practica.sql
                                          6. git add / commit / push
6. git pull  ◀─────────────────────────── 7. (fin)
7. docker compose up -d
8. importo backup/practica.sql
```

---

## 2. Requisitos (una sola vez por máquina)

- **Docker Desktop** instalado y arrancado.
- **Git** instalado.
- El repositorio clonado.

Si alguna vez no tienes internet en clase para descargar la imagen, en casa haz:

```powershell
docker save mysql:8.4 -o mysql84.tar
```

y en clase:

```powershell
docker load -i mysql84.tar
```

---

## 3. Abre la terminal en la carpeta correcta

Todos los comandos se ejecutan donde está el `compose.yaml`, es decir, en la
carpeta `Teoría`:

```powershell
cd "D:\Users\Alumno Mañana\marcos\repositorios\accesoDatos\RA2-JDBC\Teoría"
```

Comprueba que estás en el sitio correcto:

```powershell
Get-ChildItem compose.yaml
```

---

## 4. Comandos básicos de Docker Compose

| Acción | Comando |
| --- | --- |
| Arrancar MySQL en segundo plano | `docker compose up -d` |
| Ver si está funcionando | `docker compose ps` |
| Ver los logs (por si falla) | `docker compose logs -f mysql` |
| Parar el contenedor (los datos se conservan) | `docker compose down` |
| Parar y **borrar los datos** de esta máquina | `docker compose down` + `Remove-Item -Recurse -Force mysql-data` |

Espera a que el servidor esté listo antes de importar. Puedes comprobarlo con:

```powershell
docker compose exec mysql mysqladmin ping -ualumno -palumno123
```

Cuando responda `mysqld: ready for connections` / `mysqld is alive`, ya puedes
importar. Si falla, espera 5–10 segundos y repite.

---

## 5. De casa a clase (publicar tus datos)

### Paso 5.1 — Exportar la base de datos a `backup/practica.sql`

> Importante: usa `cmd /c "..."`. En PowerShell 5.1 el `>` y el `<` cambian la
> codificación y te pueden romper los acentos (`Botánico`, `Fisiología`…).
> `cmd /c` escribe y lee los bytes tal cual, y el SQL sigue siendo válido.

```powershell
mkdir backup -Force
cmd /c "docker compose exec -T mysql mysqldump -ualumno -palumno123 --single-transaction --no-tablespaces --set-gtid-purged=OFF practica > backup\practica.sql"
```

Qué hace cada opción:

- `-ualumno -palumno123`: usuario y contraseña definidos en el compose.
- `--single-transaction`: saca una copia coherente sin bloquear la BBDD.
- `--no-tablespaces`: evita errores de permisos con MySQL 8.
- `--set-gtid-purged=OFF`: evita líos si la BBDD usa GTID.
- `practica`: es el nombre de la base de datos que crea el compose.

Comprueba que el fichero tiene contenido:

```powershell
Get-Item backup\practica.sql | Select-Object Name, Length
```

### Paso 5.2 — Parar el contenedor (opcional pero recomendable)

```powershell
docker compose down
```

### Paso 5.3 — Subir los cambios a Git

```powershell
git add compose.yaml backup/practica.sql
git status
git commit -m "Actualiza dump de MySQL para clase"
git push
```

> `git status` te sirve para confirmar que **no** estás añadiendo `mysql-data/`.

---

## 6. En clase: recibir y restaurar

### Paso 6.1 — Traer los cambios

```powershell
git pull
```

### Paso 6.2 — Empezar de cero en esta máquina e importar

La forma más fiable de que los datos coincidan exactamente con los de casa es
borrar los datos locales de esta máquina y volver a importar el `.sql`:

```powershell
docker compose down
Remove-Item -Recurse -Force mysql-data
docker compose up -d
docker compose exec mysql mysqladmin ping -ualumno -palumno123
```

Cuando MySQL esté listo, importa:

```powershell
cmd /c "docker compose exec -T mysql mysql -ualumno -palumno123 practica < backup\practica.sql"
```

Listo. Ya tienes los mismos datos que en casa.

> Si prefieres no borrar `mysql-data`, puedes importar directamente: el
> `mysqldump` incluye `DROP TABLE IF EXISTS`, así que las tablas se recrean.
> Aun así, si en casa borraste una tabla, aquí podría quedarse "vieja". Por eso
> es más limpio el reset de arriba.

### Paso 6.3 — Conectar desde Java

La URL cambia respecto a un MySQL instalado en el PC. Aquí el host escucha en
el puerto **3307**:

```
jdbc:mysql://localhost:3307/practica
```

Usuario `alumno`, contraseña `alumno123`.

> El compose crea la BBDD **`practica`**, pero los ejemplos del proyecto hablan
> de `ra2_botanico`. Elige una opción:
> - importar los datos dentro de `practica` y usar esa URL, o
> - cambiar `MYSQL_DATABASE` en `compose.yaml` a `ra2_botanico` y usar
>   `jdbc:mysql://localhost:3307/ra2_botanico`.

---

## 7. De clase a casa (el mismo proceso al revés)

En clase, cuando termines:

```powershell
mkdir backup -Force
cmd /c "docker compose exec -T mysql mysqldump -ualumno -palumno123 --single-transaction --no-tablespaces --set-gtid-purged=OFF practica > backup\practica.sql"
docker compose down
git add compose.yaml backup/practica.sql
git commit -m "Dump de MySQL de la clase"
git push
```

En casa, al llegar:

```powershell
git pull
docker compose down
Remove-Item -Recurse -Force mysql-data
docker compose up -d
docker compose exec mysql mysqladmin ping -ualumno -palumno123
cmd /c "docker compose exec -T mysql mysql -ualumno -palumno123 practica < backup\practica.sql"
```

---

## 8. Resumen en una tabla

| Momento | Comandos |
| --- | --- |
| **Antes de irte** (casa o clase) | `mysqldump` → `backup/practica.sql`, `git add`, `git commit`, `git push` |
| **Al llegar** (casa o clase) | `git pull`, `docker compose up -d`, `mysqladmin ping`, importar el `.sql` |
| **Reset limpio** | `docker compose down` + `Remove-Item -Recurse -Force mysql-data` |

---

## 9. Por qué `cmd /c` y no `>` / `<` directamente

Estás usando **Windows PowerShell 5.1**, y ahí:

- `comando > fichero` guarda el texto en **UTF-16**, y MySQL no lo entiende
  (verás errores raros o acentos rotos).
- `comando < fichero` **no existe** en PowerShell (da error de sintaxis).

Por eso todos los ejemplos usan:

```powershell
cmd /c "docker compose exec -T mysql mysqldump ... > backup\practica.sql"
cmd /c "docker compose exec -T mysql mysql ... < backup\practica.sql"
```

El `cmd /c` ejecuta la redirección con la codificación correcta y sin romper
nada. Alternativa: usar **Git Bash** o `cmd.exe` en lugar de PowerShell.

---

## 10. Problemas típicos

| Síntoma | Causa / solución |
| --- | --- |
| `port is already allocated` | Ya hay algo usando el 3307. Cambia el mapeo en el compose (p. ej. `3308:3306`) y la URL de Java. |
| `Access denied for user` | Usuario/contraseña mal, o importaste con otro. Son `alumno` / `alumno123`. |
| `Unknown database 'practica'` | El contenedor aún no ha terminado de arrancar, o el volumen es de otra versión. Espera al `mysqladmin ping` o resetea `mysql-data`. |
| El `.sql` importa pero los acentos salen mal | Exportaste/importaste con `>`/`<` de PowerShell. Usa `cmd /c`. |
| `git` quiere subir `mysql-data/` | Falta el `.gitignore` o lo añadiste con `git add -A`. Usa `git reset mysql-data` y asegúrate del `.gitignore`. |
| `git pull` da conflicto | Normalmente alguien tocó `compose.yaml` o el `.sql`. Resuelve el conflicto, o si el `.sql` es tuyo: `git checkout --theirs backup/practica.sql` (o `--ours`) y vuelve a importar. |
| En clase no hay internet | Lleva la imagen con `docker save` / `docker load` (ver punto 2). |
| Quiero empezar de cero sin perder el compose | `docker compose down` y borra `mysql-data`. El compose crea la BBDD vacía otra vez. |

---

## 11. Cuidados con Git

- **Nunca** subas `mysql-data/`: añade un `.gitignore` en esta carpeta con:

  ```gitignore
  mysql-data/
  ```

- El `backup/practica.sql` **sí** se sube (es tu "maleta" de datos). Si algún día
  se hace muy grande, puedes dejar de versionarlo y llevarlo por USB/nube, pero
  entonces tendrás que acordarte de copiarlo a mano.
- Haz `commit` **después** de generar el dump, no antes, para que el `.sql`
  subido coincida con lo último que hiciste.
- Si trabajas en las dos máquinas a la vez sin hacer `pull`/`push`, tendrás
  conflictos. El orden correcto siempre es: **pull al llegar, push al irte.**

### Primera vez: la carpeta `Teoría` aún no está en Git

Ahora mismo `RA2-JDBC/Teoría/` aparece como *untracked* (`??`) en `git status`.
Antes del primer viaje tienes que añadirla (el `.gitignore` ya evita subir
`mysql-data/`, `.gradle/`, `.idea/`, `build/` y los `.sqlite`):

```powershell
git add RA2-JDBC/Teoría/compose.yaml RA2-JDBC/Teoría/GUIA-DOCKER-GIT-MYSQL.md RA2-JDBC/Teoría/.gitignore
git add RA2-JDBC/Teoría/build.gradle.kts RA2-JDBC/Teoría/settings.gradle.kts
git add RA2-JDBC/Teoría/gradle RA2-JDBC/Teoría/gradlew RA2-JDBC/Teoría/gradlew.bat
git add RA2-JDBC/Teoría/README.md RA2-JDBC/Teoría/sql RA2-JDBC/Teoría/src RA2-JDBC/Teoría/tools
git status
git commit -m "Añade proyecto RA2 y guía de MySQL con Docker"
git push
```

Revisa siempre `git status` antes del `commit`: **no** debe aparecer
`mysql-data/`, `.idea/`, `.gradle/` ni ningún `.sqlite`.
