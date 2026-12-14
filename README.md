# SIGU-UCN

Sistema integrado de gestión universitaria desarrollado en Java con Javalin, JPA/Hibernate, PostgreSQL, Maven y Docker. El proyecto se construye sobre una base común provista por el docente y está organizado en módulos funcionales desarrollados por equipos, respetando una arquitectura compartida, principios SOLID, persistencia y testing.

## Descripción del proyecto

Este proyecto corresponde a una plataforma académica de desarrollo de software orientada a la construcción de un sistema integrado de gestión universitaria. La aplicación busca centralizar distintos servicios institucionales, tales como reservas, biblioteca, soporte, inventario, eventos, tutorías y estacionamientos, sobre una misma base técnica y arquitectónica.

Cada equipo desarrollará un módulo funcional dentro del sistema, integrándose al menú principal, a la base de datos común y a la estructura general del proyecto. La finalidad es obtener, al finalizar el semestre, un sistema único, coherente e integrado.

## Requisitos previos

Antes de ejecutar el proyecto, asegúrese de tener instalado lo siguiente:

- JDK 21 seleccionado en `JAVA_HOME`. Comprueba con `mvn -v`.
- Maven 3.9 o superior.
- Docker Engine o Docker Desktop con Docker Compose v2.
- PostgreSQL 16 con soporte para `btree_gist`. Compose incluye el servidor; para usar una instancia local se requiere `psql`.
- IntelliJ IDEA o un IDE equivalente

## Estructura general del proyecto

```text
sigu-ucn/
├── docker-compose.yml
├── pom.xml
├── db/
│   └── init/
│       ├── 01_scheme.sql
│       └── 02_seed.sql
├── src/
│   ├── main/
│   │   ├── java/
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── META-INF/
│   │       │   └── persistence.xml
│   │       ├── jte/
│   │       └── static/
│   └── test/
└── README.md
```

## Tecnologías utilizadas

- Java
- Javalin
- JPA / Hibernate
- PostgreSQL
- Maven
- Docker
- JTE
- jQuery
- JUnit 5
- Mockito

---

## 1. Instalación limpia del módulo de estacionamientos

Ejecuta los pasos desde la raíz del repositorio con PowerShell 7. La configuración usa PostgreSQL en `localhost:5432`, base `sigu_ucn`, y la aplicación en `localhost:7000`. Para una instalación limpia, usa un entorno aislado con ambos puertos libres y sin un volumen previo de SIGU.

### Crear el esquema base

```powershell
docker compose up -d
docker compose exec -T postgres pg_isready -U postgres -d sigu_ucn
```

Espera a que el servicio acepte conexiones. En un volumen nuevo, Compose aplica `db/init/01_scheme.sql` y `db/init/02_seed.sql`. Las tablas de estacionamientos se instalan en el paso siguiente.

Como alternativa, en una instancia local aislada de PostgreSQL, crea la base `sigu_ucn` y usa el rol local de demostración que espera `persistence.xml`. Aplica los dos scripts:

```powershell
psql -X -U postgres -h localhost -d sigu_ucn -v ON_ERROR_STOP=1 -f db/init/01_scheme.sql -f db/init/02_seed.sql
```

### Aplicar las migraciones del grupo 9

Aplica los archivos de `db/migrations/grupo-9` en este orden: 001 vehículos, 002 espacios, 003 reservas, 004 tipos de espacio, 005 exclusiones de reservas y 006 ocupaciones, autorizaciones y rol de encargado. Ejecútalos una sola vez sobre una instalación limpia. El rol que aplica la migración 005 debe poder habilitar `btree_gist`.

```powershell
$migraciones = Get-ChildItem db/migrations/grupo-9 -Filter *.sql | Sort-Object Name
foreach ($archivo in $migraciones) {
    Get-Content -Raw $archivo.FullName | docker compose exec -T postgres psql -X -U postgres -d sigu_ucn -v ON_ERROR_STOP=1
    if ($LASTEXITCODE -ne 0) { throw "Falló $($archivo.Name). Revisa el error antes de continuar." }
}
```

En una instancia local, sustituye la línea de Docker en el bucle por:

```powershell
psql -X -U postgres -h localhost -d sigu_ucn -v ON_ERROR_STOP=1 -f $archivo.FullName
```

### Preparar la cuenta de encargado

Abre `psql` con `docker compose exec postgres psql -X -U postgres -d sigu_ucn` o, en la instancia local, con `psql -X -U postgres -h localhost -d sigu_ucn`. Ejecuta lo siguiente una vez únicamente en la base de demostración y elige una clave temporal exclusiva de esa cuenta:

```sql
\prompt 'Clave temporal de demostración: ' clave_demo
INSERT INTO usuarios (nombre, correo, password, activo, rol_id)
SELECT 'Encargado Demo', 'encargado@sigu.test', :'clave_demo', TRUE, id
FROM roles WHERE nombre = 'ENCARGADO_ESTACIONAMIENTO';
```

La inserción debe informar `INSERT 0 1`. Si informa `INSERT 0 0`, comprueba que se aplicó la migración 006. Esta cuenta permite abrir **Registrar ingreso** y **Registrar salida**. Usa el administrador del seed para crear una plaza común habilitada y una cuenta de estudiante o docente para reservar.

## 2. Compilar y ejecutar

```powershell
mvn compile
mvn exec:java "-Dexec.mainClass=cl.ucn.app.main.Main"
```

Maven necesita acceso a sus repositorios en la primera ejecución. También puedes ejecutar `cl.ucn.app.main.Main` desde IntelliJ IDEA con el JDK 21 y el proyecto Maven cargado.

Abre [la aplicación local](http://localhost:7000/login) e inicia sesión con la cuenta de demostración. El primer inicio de sesión comprueba la conexión y el esquema mediante Hibernate.

Para detener el servicio de Compose conservando los datos, ejecuta `docker compose stop`.

## 3. Ejecutar pruebas

```powershell
mvn test
```

Las pruebas PostgreSQL del módulo requieren sus bases aisladas. Cada clase comprueba el nombre de su base y crea un esquema temporal.

---

## 4. Configuración de persistencia

La configuración JPA se encuentra en:

```text
src/main/resources/META-INF/persistence.xml
```

La configuración general de la aplicación se encuentra en:

```text
src/main/resources/application.properties
```

### Base de datos esperada

- Host: `localhost`
- Puerto: `5432`
- Base de datos: `sigu_ucn`
- Usuario: `postgres`
- Contraseña: `postgres`

---

## 5. Scripts SQL

Los scripts de creación e inicialización se encuentran en:

```text
db/init/
```

### Archivos incluidos

- `01_scheme.sql`: crea la estructura base de tablas
- `02_seed.sql`: inserta datos iniciales

---


## 6. Arquitectura del sistema

El proyecto adopta una arquitectura organizada en **3 capas principales**, con el objetivo de mantener una separación clara de responsabilidades, favorecer la mantenibilidad y facilitar el testing.

### 6.1. Capa de presentación

Corresponde a la interacción con el usuario y al manejo de las solicitudes HTTP. Esta capa incluye:

- rutas (`routes/`);
- controladores (`controller/`);
- vistas Java Template Engine (`resources/jte/`).

Sus responsabilidades principales son:

- recibir peticiones del navegador;
- obtener parámetros de formularios o rutas;
- delegar la lógica al servicio correspondiente;
- renderizar vistas o redirigir al usuario.

### 6.2. Capa de negocio

Corresponde a la lógica de aplicación y reglas del sistema. Esta capa incluye principalmente:

- servicios (`service/`);
- DTOs, cuando sean necesarios (`dto/`).

Sus responsabilidades principales son:

- validar reglas del dominio;
- coordinar operaciones entre controladores y repositorios;
- encapsular la lógica del sistema sin depender de la interfaz web.

### 6.3. Capa de persistencia

Corresponde al acceso a datos y a la comunicación con la base de datos PostgreSQL. Esta capa incluye:

- repositorios (`repository/`);
- entidades del modelo (`model/`);
- configuración JPA (`config/`, `persistence.xml`).

Sus responsabilidades principales son:

- consultar y actualizar datos;
- mapear objetos Java a tablas mediante JPA/Hibernate;
- aislar el acceso a persistencia del resto del sistema.

### 6.4. Flujo general entre capas

El flujo esperado del sistema es el siguiente:

```text
Navegador
   ↓
Ruta
   ↓
Controlador
   ↓
Servicio
   ↓
Repositorio
   ↓
Base de datos
```

La respuesta vuelve en sentido inverso hasta llegar nuevamente al navegador.

### 6.5. Ejemplo: flujo de autenticación (login)

A continuación se muestra un ejemplo simplificado para ayudar a comprender cómo interactúan las capas del sistema.

#### Paso 1: el usuario accede a la página de login

El navegador solicita la ruta:

```text
/login
```

La ruta correspondiente delega la operación al controlador de autenticación, el cual renderiza la vista `login.jte`.

#### Paso 2: el usuario envía el formulario

El formulario envía una petición `POST` a la ruta:

```text
/login
```

La ruta deriva la solicitud al método `doLogin(...)` del `AuthController`.

#### Paso 3: el controlador recibe los datos

El controlador obtiene los parámetros del formulario:

- correo;
- contraseña.

Luego delega la validación al servicio de autenticación.

#### Paso 4: el servicio ejecuta la lógica del login

El `AuthService` verifica:

- que el usuario exista;
- que esté activo;
- que la contraseña sea válida.

Para ello, utiliza el repositorio correspondiente.

#### Paso 5: el repositorio consulta la base de datos

El `UsuarioRepository` consulta la base de datos usando JPA/Hibernate para buscar el usuario por correo.

#### Paso 6: el controlador decide la respuesta

Si la autenticación es correcta:

- guarda datos del usuario en sesión;
- redirige a `/home`.

Si la autenticación falla:

- vuelve a renderizar `login.jte`;
- muestra un mensaje de error al usuario.

### 6.6. Beneficio de esta arquitectura

Esta organización en capas permite:

- evitar mezclar HTML, reglas de negocio y acceso a datos en una misma clase;
- facilitar el trabajo modular por equipos;
- mejorar la comprensión del proyecto;
- hacer pruebas unitarias e integración de manera más ordenada.


---

## 6. Flujo de trabajo recomendado para estudiantes

1. Clonar el repositorio.
2. Levantar la base de datos con Docker.
3. Abrir el proyecto en IntelliJ IDEA.
4. Verificar que Maven descargue las dependencias.
5. Ejecutar la clase principal `Main`.
6. Trabajar únicamente en la rama asignada al equipo.
7. Subir cambios mediante `git push`.
8. Solicitar integración mediante pull request hacia `develop`.

---

## 7. Notas importantes

- No trabajar directamente sobre `main`.
- No trabajar directamente sobre `develop`.
- Cada equipo debe usar únicamente su rama asignada.
- Los cambios sobre la base de datos deben documentarse y versionarse correctamente.
- Las tablas base no deben modificarse sin coordinación previa.

---

## 8. Solución de problemas comunes

### Error: la aplicación no conecta a la base de datos

Verifique que PostgreSQL esté en ejecución:

```bash
docker compose ps
```

Si no está activo, levántelo con:

```bash
docker compose up -d
```

### Error: las tablas no existen

Comprueba el esquema base y las migraciones 001 a 006 en la base a la que apunta la aplicación. Consulta el paso de instalación limpia para verificar el orden.

### Error: no se encuentra la unidad de persistencia

Verifique que el archivo exista en:

```text
src/main/resources/META-INF/persistence.xml
```

### Error: el puerto 5432 o 7000 está ocupado

Usa un entorno aislado con esos puertos libres. Si el 5432 está ocupado, puedes usar la alternativa local en otro puerto. Añade `-p PUERTO` a los comandos de `psql` y ajusta la URL JDBC de `persistence.xml` únicamente en tu copia de demostración.
Si el 7000 también está ocupado, ajusta `app.start(7000)` en `Main.java` de esa copia y usa el nuevo puerto al abrir el navegador.

---

## 9. Integración del proyecto

La base del sistema será común para todos los equipos. Cada grupo desarrollará un módulo funcional dentro de la misma arquitectura, respetando:

- la estructura de paquetes;
- la configuración base;
- el modelo de persistencia;
- la navegación principal del sistema.
