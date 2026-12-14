# Demo Grupo 4: tickets de soporte

Esta carpeta existe solo en la rama `demo-grupo-4`, que sale de `grupo-4`. Sirve para levantar el proyecto completo en otro PC y hacer la demo en vivo de la defensa del Entregable 3. No se fusiona con `main`.

## Qué hay aquí

| Archivo | Para qué sirve |
| --- | --- |
| `LEEME.md` | Este archivo: requisitos, orden general y problemas conocidos. |
| `COMANDOS.md` | Los comandos para levantar todo y qué hace cada uno. |
| `GUION-DEMO.md` | El paso a paso de la demo, con lo que debe aparecer en pantalla. |

## Requisitos del PC

- Git
- Java 17 o superior (`java -version`)
- Maven 3.9 o superior (`mvn -v`)
- Docker con Docker Compose (`docker compose version`)
- Dos navegadores distintos, o uno con ventana normal y ventana privada (ver "Sesiones" más abajo)
- Los puertos 5432 (PostgreSQL) y 7000 (la app) libres

## Orden general

1. Clonar el repositorio y cambiarse a la rama `demo-grupo-4`.
2. Levantar PostgreSQL con Docker. La primera vez crea la base, carga los datos de ejemplo y corre las 9 migraciones del Grupo 4.
3. Compilar y levantar la app con Maven.
4. Abrir `http://localhost:7000` y seguir `GUION-DEMO.md`.

Los comandos exactos están en `COMANDOS.md`. Al inicio de ese archivo hay un bloque "Todo de una" que limpia la base y levanta la app con un solo copiar y pegar.

## Usuarios de prueba

Vienen en `db/init/02_seed.sql` y en `db/migrations/G4_03_rolTecnico.sql`. Solo existen en la base local.

| Rol | Correo | Contraseña |
| --- | --- | --- |
| Administrador | `admin@sigu.cl` | `admin123` |
| Estudiante (solicitante) | `estudiante@sigu.cl` | `estudiante123` |
| Técnico (id 4) | `tecnico@sigu.cl` | `tecnico123` |
| Docente | `docente@sigu.cl` | `docente123` |

## Problemas conocidos

### La app arranca pero el login da "Server Error"

En el log aparece `invalid value for parameter "TimeZone": "Chile/Continental"`. Pasa cuando el sistema operativo tiene la zona horaria `Chile/Continental`: Java se la manda a PostgreSQL y PostgreSQL 16 no la acepta. Se arregla levantando la app con `-Duser.timezone=America/Santiago`. Los comandos de `COMANDOS.md` ya lo incluyen.

### Sesiones

La sesión se guarda en una cookie. Dos pestañas del mismo navegador comparten la cookie, así que no se puede tener al estudiante y al técnico abiertos a la vez en la misma ventana. Para tener los tres roles abiertos a la vez:

- Ventana 1: Chrome normal, estudiante.
- Ventana 2: Chrome en ventana privada (incógnito), administrador.
- Ventana 3: Firefox (u otro navegador), técnico.

### Los números de ticket no parten en 1

La base guarda los tickets de los ensayos anteriores, y `mvn test` también avanza la numeración aunque borre sus propios tickets. Para partir de cero hay dos formas, explicadas en la sección 4 de `COMANDOS.md`:

- Reinicio completo: detén la app y pega el bloque "Todo de una" de `COMANDOS.md`, que borra la base, la vuelve a crear y levanta la app. Esto borra todos los datos de la base local.
- Solo tickets, sin apagar nada: `docker exec sigu_ucn_postgres psql -U postgres -d sigu_ucn -c "TRUNCATE tickets RESTART IDENTITY CASCADE; DELETE FROM usuarios WHERE id > 4;"`. Borra los tickets, su historial, sus comentarios y los usuarios registrados en los ensayos, y deja los 4 usuarios de prueba.

### El log muestra muchísimas líneas DEBUG

Es normal: el proyecto base deja el log en modo DEBUG. Lo que importa es que `http://localhost:7000` responda.
