# Guion de la demo en vivo

Sigue el ciclo de vida de un ticket, igual que la diapositiva 7: **Crear → Asignar → Resolver → Comentar → Cerrar → Filtrar**. En la mayoría de los pasos se muestra primero un error controlado y después el caso correcto.

Antes de empezar, la base debe estar limpia y la app levantada (ver `COMANDOS.md`). Con la base limpia, el ticket de la demo será el **#1**.

## Preparación (antes de que te toque presentar)

1. Limpia la base y levanta la app (sección 4 de `COMANDOS.md`). Con la app detenida:
   - `docker compose down -v`
   - `docker compose up -d`
   - levanta la app con el comando de `COMANDOS.md`.

   Si la app ya está corriendo y solo quieres borrar los tickets de los ensayos, basta con:
   - `docker exec sigu_ucn_postgres psql -U postgres -d sigu_ucn -c "TRUNCATE tickets RESTART IDENTITY CASCADE; DELETE FROM usuarios WHERE id > 4;"`

   Si corriste `mvn test`, limpia después de las pruebas, no antes.
2. Abre las tres ventanas (ver "Sesiones" en `LEEME.md`) e inicia sesión en cada una:
   - **Ventana A**, estudiante: `estudiante@sigu.cl`
   - **Ventana B**, administrador: `admin@sigu.cl`
   - **Ventana C**, técnico: `tecnico@sigu.cl`
3. En las tres, entra al menú **Grupo 4 - Soporte** (`http://localhost:7000/soporte`).
4. Deja la terminal de la app a mano por si hay que mostrar el log.

Cada rol ve una pantalla distinta: el estudiante ve "Crear nuevo ticket" y "Comentarios"; el admin además ve "Registrar usuario" y "Asignar tickets"; el técnico no ve el formulario de creación (RN09: un técnico no abre tickets) y en su lugar ve "Clasificar", "Prioridad", "Iniciar resolución" y "Cerrar ticket".

## Paso 1. El estudiante crea un ticket (HU01), ventana A

1. Escribe en **Descripción**: `No puedo entrar al aula virtual desde el laboratorio`.
2. Error controlado: en **Título** escribe solo espacios y pulsa **Crear ticket**.
   - Aparece en rojo: *Los datos enviados no son válidos: El título del ticket es obligatorio.*
   - Qué decir: si el título queda vacío, el navegador lo bloquea antes de enviar. Con espacios, el formulario lo deja pasar, pero el servidor lo rechaza igual con un 400. La regla vive en el servidor, no solo en la vista.
3. Escribe el título `Sin acceso al aula virtual` y pulsa **Crear ticket**.
   - Aparece en verde: *Ticket creado correctamente.*
4. Pulsa **Filtrar** en "Tickets registrados": se ve `#1 — Sin acceso al aula virtual | CREADO | Sin definir`.

## Paso 2. El administrador asigna el ticket (HU02), ventana B

1. Recarga la página para ver el ticket nuevo.
2. Baja hasta **Asignar tickets a técnicos (HU02)**.
3. En **Ticket pendiente** elige `#1 — Sin acceso al aula virtual` y en **Técnico de soporte** elige `Tecnico Demo (#4)`.
4. Pulsa **Asignar ticket**.
   - Aparece: *Ticket asignado correctamente.*
   - El ticket sale de la lista de pendientes, porque esa lista solo muestra tickets en estado CREADO.

**Opcional, registrar usuario (HU06), si sobra tiempo:**

1. En **Registrar usuario** llena RUT `11111111-1`, un nombre, un correo nuevo, una contraseña y el rol `TECNICO`. Pulsa **Registrar usuario**: aparece *Usuario registrado correctamente.*
2. Repite con el mismo RUT y otro correo: aparece *Los datos enviados no son válidos: El RUT o correo ya está registrado.*
3. Un RUT con dígito verificador incorrecto (por ejemplo `11111111-2`) también se rechaza.

## Paso 3. El técnico trabaja el ticket (HU07, HU08 y HU03), ventana C

1. Recarga la página. En "Comentarios" el ticket aparece como `#1 — Sin acceso al aula virtual (ASIGNADO)`.
2. **Clasificar ticket (HU07):** elige el #1 y la categoría `Conectividad`, y pulsa **Clasificar ticket**.
   - Aparece: *Ticket clasificado correctamente.* El ticket sale de esa lista, porque la categoría se define una sola vez.
3. **Prioridad (HU08):** elige el #1 y la prioridad `Alta`, y pulsa **Guardar prioridad**.
   - Aparece: *Prioridad guardada correctamente.* y "Prioridad actual: ALTA".
4. **Iniciar resolución (HU03):** elige el #1 y pulsa **Iniciar resolución**.
   - Aparece: *El ticket ahora está en resolución.*
   - El ticket pasa a EN_RESOLUCION y aparece en "Cerrar ticket".

## Paso 4. El estudiante comenta (HU04), ventana A

1. Recarga la página.
2. En **Comentarios del ticket** elige `#1 … (EN_RESOLUCION)` y pulsa **Actualizar comentarios**.
3. Escribe `¿Hay alguna novedad? Necesito entrar antes de las 18:00.` y pulsa **Agregar comentario**.
   - Aparece: *Comentario agregado correctamente.* y el comentario en la lista.
4. Opcional: en la ventana C el técnico ve el mismo comentario y puede responder. Solo el solicitante y el técnico asignado pueden comentar.

## Paso 5. El técnico cierra el ticket (HU05), ventana C

1. Recarga la página y baja hasta **Cerrar ticket (HU05)**. Elige el #1.
2. Error controlado: deja **Resolución** vacía y pulsa **Cerrar ticket**.
   - Debe aparecer: *Los datos enviados no son válidos: La resolución es obligatoria.*
   - Qué decir: no se puede cerrar un ticket sin dejar registro de cómo se resolvió.
3. Escribe `Se restableció la contraseña de la cuenta institucional y se probó el acceso desde el laboratorio.` y pulsa **Cerrar ticket**.
   - Debe aparecer: *Ticket cerrado correctamente.*
4. En la ventana A (estudiante), recarga y elige el #1 en Comentarios: el estado muestra **— Solo lectura** y no deja escribir. Un ticket cerrado no se modifica.
5. Pulsa **Ver historial del ticket (HU09)**: aparece cada cambio de estado con quién lo hizo.

## Paso 6. El administrador filtra (HU10), ventana B

1. Recarga la página. En **Tickets registrados**:
   - Estado `CERRADO` y **Filtrar**: aparece *1 ticket(s).* con el #1.
   - Estado `Todos`, prioridad `ALTA` y técnico ID `4`: también aparece el #1.
   - Estado `CREADO` y **Filtrar**: aparece *No hay tickets con esos filtros.*
2. Cierre: el ticket recorrió los cuatro estados (CREADO, ASIGNADO, EN_RESOLUCION y CERRADO) con un responsable distinto en cada paso, y todo quedó en el historial.

## Si algo falla en vivo

- **"Server Error" al iniciar sesión:** es la zona horaria. Detén la app y levántala con `MAVEN_OPTS` (ver `COMANDOS.md`).
- **No aparece el técnico al asignar:** faltan las migraciones. Corre `docker compose down -v` y `docker compose up -d`, y reinicia la app.
- **Un botón no hace nada:** recarga la página (`F5`). Las listas se cargan al abrir la página.
- **Se cae todo:** pasa a la diapositiva 8 (pruebas) y corre `mvn test -Duser.timezone=America/Santiago` en otra terminal para mostrar las 89 pruebas en verde (detalles en la sección 5 de `COMANDOS.md`).

## Qué se probó antes de escribir esta guía

Se probaron en vivo en `grupo-4`, el 13/12/2026, los pasos 1, 2 (con HU06 y el RUT repetido) y 3, y la pantalla del técnico sin el formulario de creación. Los pasos 4, 5 y 6 se armaron con los mensajes que hay en el código. Haz un ensayo completo en el PC de la demo antes de la defensa.
