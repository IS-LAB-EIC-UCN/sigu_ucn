# Comandos para levantar todo

Todos los comandos se corren desde la carpeta raíz del proyecto (`sigu_ucn/`), salvo el primero.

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

## 4. Pruebas automáticas (opcional, antes de la demo)

```bash
mvn test
```
Corre las 89 pruebas: 84 unitarias (JUnit 5 y Mockito) y 5 de integración contra PostgreSQL. Con la base levantada deben pasar todas. Si la base está apagada, las 5 de integración se saltan en vez de fallar. Córrelo con la app detenida o en otra terminal.

## 5. Apagar todo al terminar

- `Ctrl+C` en la terminal de la app la detiene.

```bash
docker compose down
```
Apaga y elimina el contenedor, pero **conserva** los datos (el volumen). Para borrar también los datos, usa `docker compose down -v`.

## Resumen rápido (Linux o macOS)

```bash
docker compose down -v
```
```bash
docker compose up -d
```
```bash
mvn clean compile
```
```bash
MAVEN_OPTS="-Duser.timezone=America/Santiago" mvn exec:java -Dexec.mainClass="cl.ucn.app.main.Main"
```
