# Comandos para levantar todo

Todos los comandos se corren desde la carpeta raíz del proyecto (`sigu_ucn/`), salvo el primero.

## Todo de una: base limpia y app arriba

Para empezar la demo. Si la app ya estaba corriendo, detenla antes con `Ctrl+C`. Luego, desde la carpeta `sigu_ucn/`, copia y pega el bloque de tu sistema.

Linux o macOS:

```bash
docker compose down -v && docker compose up -d && echo "Esperando a PostgreSQL..." && until docker exec sigu_ucn_postgres pg_isready -h localhost -U postgres -q 2>/dev/null; do sleep 1; done && MAVEN_OPTS="-Duser.timezone=America/Santiago" mvn clean compile exec:java -Dexec.mainClass="cl.ucn.app.main.Main"
```

Windows (PowerShell):

```powershell
docker compose down -v; docker compose up -d; Write-Host "Esperando a PostgreSQL..."; do { Start-Sleep 1; docker exec sigu_ucn_postgres pg_isready -h localhost -U postgres -q 2>$null } until ($LASTEXITCODE -eq 0); $env:MAVEN_OPTS="-Duser.timezone=America/Santiago"; mvn clean compile exec:java "-Dexec.mainClass=cl.ucn.app.main.Main"
```

En orden: borra la base con todos sus datos, la vuelve a crear (tablas, 4 usuarios de prueba y las 9 migraciones), espera a que PostgreSQL termine de crearla, compila y arranca la app en `http://localhost:7000`. PostgreSQL solo acepta conexiones cuando terminó de correr las migraciones, así la app nunca parte con la base a medias. La terminal queda mostrando el log de la app; déjala abierta durante la demo.

Con la base limpia, el ticket de la demo será el #1. Si es la primera vez en ese PC, Maven descarga las dependencias y tarda unos minutos más.

Las secciones siguientes explican cada paso por separado.

## 1. Traer el código

```bash
git clone https://github.com/IS-LAB-EIC-UCN/sigu_ucn.git
```
Descarga el repositorio. Si ya lo tienes clonado, sáltalo y usa `git fetch origin`, que trae las ramas nuevas sin tocar tus archivos.

```bash
cd sigu_ucn
git switch demo-grupo-4
```
Entra a la carpeta y se cambia a la rama de la demo. Git crea la rama local a partir de `origin/demo-grupo-4`.

## 2. Base de datos

```bash
docker compose down -v
```
Apaga el contenedor de PostgreSQL y **borra su volumen**, es decir, todos los datos de la base local. Úsalo antes de la demo para partir con la base limpia (tickets desde el #1). Si es la primera vez en ese PC, no hace nada y no falla.

```bash
docker compose up -d
```
Crea y arranca el contenedor `sigu_ucn_postgres` (PostgreSQL 16) en segundo plano. Si el volumen está vacío, corre en orden los scripts de `db/init/`:

- `01_scheme.sql` crea las tablas base;
- `02_seed.sql` crea los roles y los usuarios admin, docente y estudiante;
- `03_migrations.sql` corre las 9 migraciones del Grupo 4 de `db/migrations/` (tickets, asignación, rol técnico y usuario técnico, historial, cierre, categorías, prioridad, comentarios y RUT).

```bash
docker compose ps
```
Muestra el estado del contenedor. Debe decir `Up` (corriendo).

```bash
docker exec sigu_ucn_postgres psql -U postgres -d sigu_ucn -c "select id, correo from usuarios order by id"
```
Consulta la base dentro del contenedor. Deben aparecer 4 usuarios, con `tecnico@sigu.cl` como id 4. Si falta el técnico, las migraciones no corrieron: repite `docker compose down -v` y `docker compose up -d`.

```bash
docker compose logs -f
```
Muestra el log de PostgreSQL en vivo (sirve si algo falla al crear la base). Se sale con `Ctrl+C`; la base sigue corriendo.

## 3. La aplicación

```bash
mvn clean compile
```
Borra la carpeta `target/`, descarga las dependencias (la primera vez tarda unos minutos) y compila el código y las plantillas JTE. Debe terminar en `BUILD SUCCESS`.

En Linux o macOS:

```bash
MAVEN_OPTS="-Duser.timezone=America/Santiago" mvn exec:java -Dexec.mainClass="cl.ucn.app.main.Main"
```

En Windows (PowerShell), primero:

```powershell
$env:MAVEN_OPTS="-Duser.timezone=America/Santiago"
```

y luego:

```powershell
mvn exec:java "-Dexec.mainClass=cl.ucn.app.main.Main"
```

Arranca el servidor Javalin en `http://localhost:7000`. `MAVEN_OPTS` fija la zona horaria de Java en `America/Santiago` para evitar el error `Chile/Continental` del login (explicado en `LEEME.md`). La terminal queda ocupada mostrando el log; déjala abierta durante toda la demo. Se detiene con `Ctrl+C`.

Para comprobar que respondió, abre `http://localhost:7000` en el navegador: debe llevarte a la pantalla de inicio de sesión.

## 4. Limpiar la base antes de la demo

Hazlo justo antes de presentar, sobre todo si ensayaste en el mismo PC. Con la base limpia, el ticket de la demo será el #1. Además, el paso opcional de HU06 registra el RUT `11111111-1`, y si quedó guardado de un ensayo, la app lo rechazará como repetido.

### Opción A: reinicio completo (recomendada)

Borra la base entera y la vuelve a crear desde cero, como la primera vez.

1. Detén la app con `Ctrl+C` en su terminal. Si sigue corriendo, se queda con conexiones a una base que ya no existe.

```bash
docker compose down -v
```
Apaga PostgreSQL y borra el volumen con todos los datos.

```bash
docker compose up -d
```
Crea la base otra vez: tablas, usuarios de prueba y las 9 migraciones del Grupo 4. Tarda unos segundos.

```bash
docker exec sigu_ucn_postgres psql -U postgres -d sigu_ucn -c "select count(*) as tickets from tickets"
```
Comprueba que la base quedó vacía: debe decir `0`. Si aparece `relation "tickets" does not exist`, espera unos segundos y repítelo, porque las migraciones todavía están corriendo.

2. Levanta la app de nuevo con el comando de la sección 3.

### Opción B: borrar solo los tickets (rápida)

No apaga nada y sirve en Linux, macOS y Windows. Úsala si la base ya está creada y solo quieres sacar lo que dejaron los ensayos.

```bash
docker exec sigu_ucn_postgres psql -U postgres -d sigu_ucn -c "TRUNCATE tickets RESTART IDENTITY CASCADE; DELETE FROM usuarios WHERE id > 4;"
```
`TRUNCATE ... RESTART IDENTITY CASCADE` borra todos los tickets, su historial y sus comentarios, y reinicia la numeración para que el próximo ticket sea el #1. `DELETE FROM usuarios WHERE id > 4` borra los usuarios registrados en los ensayos y deja los 4 de prueba (admin, docente, estudiante y técnico). Debe responder `TRUNCATE TABLE` y `DELETE` seguido de un número. La app puede seguir corriendo; solo recarga las páginas abiertas.

Si el `DELETE` falla con un error de llave foránea (`violates foreign key constraint`), algún usuario de ensayo quedó usado en otra parte de la base. En ese caso usa la opción A.

## 5. Pruebas automáticas (opcional, antes de la demo)

```bash
mvn test -Duser.timezone=America/Santiago
```
En Windows (PowerShell): `mvn test "-Duser.timezone=America/Santiago"`.

Corre las 89 pruebas: 84 unitarias (JUnit 5 y Mockito) y 5 de integración contra PostgreSQL. Con la base levantada debe terminar en `Tests run: 89, Failures: 0, Errors: 0, Skipped: 0` y `BUILD SUCCESS`. Córrelo con la app detenida o en otra terminal.

Si aparece `Skipped: 5`, las pruebas de integración no pudieron conectarse a la base y se saltaron en vez de fallar. Pasa si la base está apagada o si falta `-Duser.timezone=America/Santiago` en un PC con la zona horaria `Chile/Continental`, el mismo problema del login.

Con una versión de Java muy nueva (pasó con Java 27), si Mockito falla con un error de `bytebuddy`, agrega `-DargLine=-Dnet.bytebuddy.experimental=true` al mismo comando.

Las pruebas de integración borran los tickets que crean, pero no reinician la numeración. Si corres `mvn test` antes de la demo, limpia la base después (sección 4) para que el ticket de la demo sea el #1.

## 6. Apagar todo al terminar

- `Ctrl+C` en la terminal de la app la detiene.

```bash
docker compose down
```
Apaga y elimina el contenedor, pero **conserva** los datos (el volumen). Para borrar también los datos, usa `docker compose down -v`.
