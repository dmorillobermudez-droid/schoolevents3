# Cómo grabar el vídeo de SchoolEvents (guion completo)

Este archivo tiene **todo lo que necesitas para grabar**: qué preparar, qué tener en pantalla, qué pegar en
Swagger, qué tiene que salir y qué decir en voz alta.

- Lo que va entre **«»** es para **decirlo**. No hace falta que sea literal, pero sí la idea.
- Los bloques de código son para **copiar y pegar** tal cual.
- **(cortar)** marca un tiempo muerto que quitas al editar, por ejemplo mientras haces el login.
- Duración total: unos **9-10 minutos**, en **6 clips** que se graban por separado.

---

## 0. Preparación (antes de grabar nada)

### 0.1 Programa para grabar
1. Instala **OBS Studio** (gratis, obsproject.com). También vale la **Xbox Game Bar** de Windows (`Win + Alt + R`), pero solo graba una ventana.
2. En OBS: **Fuentes → + → Captura de pantalla** (la pantalla entera) y **Captura de entrada de audio** (tu micro).
3. **Ajustes → Salida →** formato de grabación **mp4**.
4. Haz una prueba de 10 segundos y comprueba que se oye bien y se lee el código.
5. Para grabar: **Iniciar grabación** y **Detener grabación**. Un clip = una grabación.

### 0.2 Que se lea bien
- En IntelliJ: **Ctrl + rueda del ratón** o *View → Appearance → Presentation Mode* para ampliar el código.
- En el navegador con Swagger: **Ctrl + +** hasta un 125-150 %.
- Cierra notificaciones, WhatsApp, correo y pestañas personales.

### 0.3 Dejar los datos como nuevos (obligatorio antes de cada sesión de grabación)
Reiniciar la app **no** basta: `data.sql` solo inserta lo que falta, así que lo que hayas cambiado se queda.

1. **Para la app** en IntelliJ (botón cuadrado rojo).
2. En **DBeaver**, abre un editor SQL sobre la base **schoolevents** y ejecuta:
   ```sql
   DROP SCHEMA public CASCADE;
   CREATE SCHEMA public AUTHORIZATION schoolevents;
   ```
3. **Arranca la app** en IntelliJ y espera a ver `Started SchoolEventsApplication`.
   > ⚠️ Si haces el paso 2 con la app arrancada, todo dará **500**. Párala y arráncala otra vez.
4. Apunta la hora. Los recordatorios del **clip 4** salen en el siguiente cuarto de hora (:00, :15, :30 o :45).

> Si te equivocas en un clip y lo quieres repetir, vuelve a hacer este reset, porque los datos ya habrán cambiado.

### 0.4 Qué tener abierto
- **IntelliJ** con estas pestañas abiertas (están en `src/main/java/es/safareyes/schoolevents/`):
  `service/EventoService.java`, `service/InscripcionService.java`, `service/PublicacionService.java`,
  `Repositorios/EventoRepository.java`, `Repositorios/InscripcionRepository.java`,
  `Validadores/RangoFechasEventoValidator.java`, `Tareas/TareasProgramadas.java`.
- **Navegador** en http://localhost:8080/swagger-ui.html
- **El PDF del enunciado**, en el apartado 7 (SchoolEvents).

### 0.5 Usuarios de prueba

| Quién | Email | Contraseña | Para qué |
|---|---|---|---|
| Lucía (organizadora) | `lucia@schoolevents.es` | `Organizador1234!` | Crear eventos, ver inscritos |
| Marcos (organizador) | `marcos@schoolevents.es` | `Organizador1234!` | Pasar lista (evento 9) |
| Hugo (1º Bach) | `hugo@alumnos.es` | `Estudiante1234!` | Ejemplos que fallan |
| Ana (2º Bach) | `ana@alumnos.es` | `Estudiante1234!` | Borrarse, avisos, publicar |
| Iván | `ivan@alumnos.es` | `Estudiante1234!` | Recordatorios |
| Admin | `admin@schoolevents.es` | `Admin1234!` | Informe |

---

## Cómo se hace cada cosa en Swagger (léelo una vez)

**Hacer login con un usuario**
1. Busca la sección **auth-controller** → despliega **`POST /api/v1/auth/login`**.
2. Pulsa **Try it out**, borra lo que hay en el cuadro y pega (cambiando el email y la contraseña):
   ```json
   {"email":"lucia@schoolevents.es","password":"Organizador1234!"}
   ```
3. Pulsa **Execute**. En *Response body* sale `"token": "eyJ..."`. Copia **solo** el texto que empieza por `eyJ`, sin las comillas.
4. Sube arriba del todo → botón **Authorize** (el candado) → pega el token → **Authorize** → **Close**.

**Cambiar de usuario:** **Authorize → Logout → Close**, y repite el login con el otro usuario.

**Lanzar una petición:** despliégala → **Try it out** → rellena el `id` y/o el cuadro *Request body* → **Execute** → mira el **Code** y el *Response body* que salen debajo.

> Consejo: los logins mételos en **(cortar)** para que el vídeo no se haga largo.

---

## Clip 1 · Presentación (1 min)

**Pantalla:** el PDF, apartado **7.1** (la historia de Lucía).
**Di:** «Hola, soy [tu nombre] y este es mi proyecto SchoolEvents. Parte de un problema real: Lucía, la presidenta del consejo estudiantil, organiza ferias de ciencias, torneos y charlas, pero los anuncia con carteles, grupos de WhatsApp y megafonía. Al final la gente no se entera a tiempo, se pierde los horarios o se olvida de apuntarse.»

**Pantalla:** el PDF, apartado **7.5** (la lista de reglas de negocio).
**Di:** «De lo que pidió Lucía salen diez reglas de negocio, de la RN-01 a la RN-10. En este vídeo voy a explicar cada una: qué pide, por qué existe, dónde está en mi código y cómo funciona en la API.»

**Pantalla:** IntelliJ, con la carpeta `service` desplegada en el árbol del proyecto.
**Di:** «Todas las reglas están en la capa de servicio, en estas clases. Cuando una regla no se cumple, el servicio lanza una excepción propia y un manejador global la convierte en el código HTTP que toca: 403 si no tienes permiso, 409 si choca con otra cosa y 422 si la petición es correcta pero el negocio no la permite.»

**Pantalla:** Swagger.
**Di:** «Para las demos voy a usar Swagger, con los usuarios de prueba que se cargan al arrancar.»

---

## Clip 2 · RN-01 y RN-02: crear eventos (2 min)

**1. Login como Lucía (cortar).** Pega en `POST /api/v1/auth/login`:
```json
{"email":"lucia@schoolevents.es","password":"Organizador1234!"}
```
Copia el token → **Authorize**.
**Di:** «Entro como Lucía, que es organizadora.»

**2. Código.** IntelliJ → `EventoService.java` → método **`validarAforoYSolape()`** (líneas 199-205). Señala los dos `if`.
**Di:** «La RN-01 dice que el aforo de un evento no puede superar el del lugar, y que no puede haber dos eventos a la vez en el mismo sitio, porque Lucía dijo que no pueden organizar dos cosas a la vez en el mismo lugar. El primer if comprueba el aforo y lanza un 422. El segundo cuenta los eventos que se solapan.»

**3. Código.** `EventoRepository.java` → consulta **`contarSolapamientos`** (líneas 46-54).
**Di:** «Dos eventos se solapan si uno empieza antes de que el otro acabe y acaba después de que el otro empiece. Excluyo los cancelados y el propio evento, para poder editarlo sin que choque consigo mismo. Si hay alguno, devuelvo 409, conflicto.»

**4. Código.** `RangoFechasEventoValidator.java` (líneas 16-26).
**Di:** «Las fechas las compruebo antes, con un validador propio: el fin tiene que ir después del inicio y la fecha límite no puede pasar del inicio. Si falla, es un 400.»

**5. Demo: crear el evento → 201.** Swagger → **evento-controller** → `POST /api/v1/eventos` → **Try it out** → pega:
```json
{
  "titulo": "Torneo de ajedrez",
  "descripcion": "Torneo abierto a todo el centro",
  "requisitos": "Traer tablero",
  "fechaInicio": "2027-03-10T10:00:00",
  "fechaFin": "2027-03-10T13:00:00",
  "fechaLimiteInscripcion": "2027-03-09T20:00:00",
  "aforo": 30,
  "categoriaId": 6,
  "lugarId": 3,
  "cursoIds": []
}
```
→ **Execute**. Debe salir **201**. Señala `"estado": "BORRADOR"` y **apunta el `id`** (normalmente **13**).
**Di:** «Creo un torneo de ajedrez en la biblioteca. Sale 201 y en estado BORRADOR.»

**6. Demo: solape → 409.** En el mismo cuadro cambia solo las horas:
`"fechaInicio": "2027-03-10T11:00:00"` y `"fechaFin": "2027-03-10T12:00:00"` → **Execute** → **409**.
**Di:** «Si intento crear otro en la misma biblioteca de 11 a 12, choca con el torneo: 409.»

**7. Demo: aforo → 422.** Vuelve a poner `T10:00:00` y `T13:00:00`, y cambia `"aforo": 30` por `"aforo": 500` → **Execute** → **422**.
**Di:** «Y si pongo 500 plazas en una biblioteca de 40, 422: el negocio no lo permite.»

**8. Código.** `EventoService.java` → **`cambiarEstado()`** (líneas 141-149).
**Di:** «La RN-02 son los estados. Un evento nace en borrador, se publica y, cuando termina, pasa a finalizado. Desde borrador o publicado se puede cancelar. Cualquier otro paso es un 422. Los estudiantes solo ven los publicados y los finalizados.»

**9. Demo: publicar → 200, y otra vez → 422.** `PATCH /api/v1/eventos/{id}/estado` → **Try it out** → `id` = **13** (el que apuntaste) → body:
```json
{"estado":"PUBLICADO"}
```
→ **Execute** → **200**. Pulsa **Execute** otra vez → **422**.
**Di:** «Lo publico: 200. Si lo intento publicar otra vez, 422, porque de publicado a publicado no se puede.»

**10. Demo: borrador sin sesión → 404.** **Authorize → Logout → Close**. `GET /api/v1/eventos/{id}` → `id` = **6** → **Execute** → **404**.
**Di:** «El evento 6 es un borrador. Sin sesión da 404 y no 403, para no revelar siquiera que existe.»

---

## Clip 3 · RN-03, RN-04 y RN-05: inscripciones (2 min 30 s)

**1. Código.** `InscripcionService.java` → método **`inscribir()`**, recórrelo de arriba abajo (líneas 40-90).
**Di:** «Las tres reglas de inscripción están en este método y se comprueban en orden: primero el curso, luego el estado y el plazo, y al final si queda plaza.»

**2. Código.** El `if` de los cursos (líneas 47-52).
**Di:** «La RN-03: si un evento tiene cursos asignados, solo se apuntan alumnos de esos cursos. Por ejemplo, la charla de orientación universitaria es solo para segundo de Bachillerato. Si no eres de ese curso, 403, porque no tienes permiso.»

**3. Código.** Los `if` de estado y fecha límite (líneas 55-62) y la búsqueda de la inscripción existente (64-70).
**Di:** «La RN-04: no te puedes apuntar a un evento cancelado, finalizado o pasada la fecha límite; eso da 422. Y solo hay una inscripción por persona: si ya tienes "me interesa" y pulsas "asistiré", se actualiza la misma en vez de crear otra.»

**4. Login como Hugo (cortar).**
```json
{"email":"hugo@alumnos.es","password":"Estudiante1234!"}
```

**5. Demo: otro curso → 403.** **inscripcion-controller** → `POST /api/v1/eventos/{id}/inscripciones` → `id` = **3** → body:
```json
{"tipo":"ASISTIRE"}
```
→ **Execute** → **403**.
**Di:** «Hugo es de primero de Bachillerato. Si intenta apuntarse a la charla de segundo, 403: "Este evento no está abierto a tu curso".»

**6. Demo: fuera de plazo → 422.** La misma petición con `id` = **4** → **422**.
**Di:** «El evento 4 ya pasó su fecha límite: 422, "El plazo de inscripción ha terminado".»

**7. Demo: actualizar la inscripción → 200.** La misma petición con `id` = **10** → **200**. Señala `"tipo": "ASISTIRE"`.
**Di:** «Hugo ya tenía "me interesa" en el evento 10. Al pedir "asistiré" devuelve 200 y no 201, porque no crea otra inscripción: actualiza la que ya tenía.»

**8. Código.** `InscripcionService.java` → **`promoverListaEspera()`** (líneas 146-165).
**Di:** «La RN-05 es la lista de espera. "Asistiré" ocupa plaza; si el aforo está lleno, quedas en espera con tu posición. Cuando alguien con plaza se borra, este método coge al primero de la lista, por orden de llegada, le da la plaza y le envía una notificación. Así nadie tiene que gestionar la lista a mano.»

**9. Código.** La llamada a **`findByIdConBloqueo`** al principio de `inscribir()` (línea 40).
**Di:** «Además, al inscribirse bloqueo la fila del evento. Si dos alumnos van a por la última plaza a la vez, el segundo espera a que termine el primero, y así nunca se pasa el aforo.»

**10. Demo: ver la lista.** **Logout** → login como **Lucía (cortar)** → `GET /api/v1/eventos/{id}/inscripciones` → `id` = **3** → **Execute**. Señala los **3 en `ACTIVA`** (Ana, Pablo, Sara) y los **2 en `EN_ESPERA`** (Diego y Marta) con su `posicionEspera`.
**Di:** «La charla tiene aforo 3 y está completa: tres con plaza y dos en espera. Diego es el primero de la lista.»

**11. Demo: Ana se borra → 204.** **Logout** → login como **Ana (cortar)**:
```json
{"email":"ana@alumnos.es","password":"Estudiante1234!"}
```
`DELETE /api/v1/eventos/{id}/inscripciones/me` → `id` = **3** → **Execute** → **204**.
**Di:** «Ana, que tenía plaza, se borra.»

**12. Demo: Diego entra solo.** **Logout** → login como **Lucía (cortar)** → `GET /api/v1/eventos/{id}/inscripciones` → `id` = **3**. Señala a **Diego en `ACTIVA`**.
**Di:** «Y Diego ha entrado solo, sin que nadie haga nada.»

---

## Clip 4 · RN-06 y RN-07: avisos y recordatorios (1 min 30 s)

> Comprueba que ya ha pasado el cuarto de hora desde que arrancaste la app; si no, los recordatorios de Iván todavía no estarán.

**1. Código.** `EventoService.java` → **`editar()`**: las líneas que guardan los valores anteriores (108-110), la llamada a `registrar()` (119-123) y la de `notificarInscritos()` (124-128).
**Di:** «La RN-06 viene de la queja número uno de Lucía: si cambian la hora o el sitio de un evento, todo el mundo tiene que enterarse. Así que, antes de cambiar nada, guardo los valores anteriores. Si el evento está publicado, cada campo que cambia se guarda en un historial con el valor anterior, el nuevo, la fecha y quién lo cambió. Y se crea una notificación para todos los inscritos. Al cancelar pasa lo mismo.»

**2. Demo: mover el concierto → 200.** Sigues como **Lucía**. `PUT /api/v1/eventos/{id}` → `id` = **10** → pega:
```json
{
  "titulo": "Concierto benéfico",
  "descripcion": "Concierto a favor de una ONG local.",
  "requisitos": "Entrada solidaria 2 €",
  "fechaInicio": "2027-01-20T19:30:00",
  "fechaFin": "2027-01-20T21:30:00",
  "aforo": 150,
  "categoriaId": 5,
  "lugarId": 1
}
```
→ **Execute** → **200**.
**Di:** «Muevo el concierto benéfico a otro día.»

**3. Demo: el historial.** `GET /api/v1/eventos/{id}` → `id` = **10** → baja hasta la lista **`cambios`**.
**Di:** «En el detalle aparece el historial: qué campo cambió y de qué valor a qué valor.»

**4. Demo: el aviso a Ana.** **Logout** → login como **Ana (cortar)** → **notificacion-controller** → `GET /api/v1/notificaciones` → **Execute**. Señala la de tipo **`EVENTO_MODIFICADO`**.
**Di:** «Ana tenía plaza en el concierto, y ya tiene el aviso del cambio.»

**5. Código.** `InscripcionService.java` → **`enviarRecordatorios()`** (líneas 171-196) y luego `TareasProgramadas.java` (líneas 19-27).
**Di:** «La RN-07 son los recordatorios: uno 24 horas antes y otro una hora antes, solo a quien tiene plaza. Lo hace una tarea programada que se ejecuta cada 15 minutos y que solo llama a este método del servicio.»

**6. Código.** Vuelve a `enviarRecordatorios()` y señala `if (!i.isRecordatorio24h())` y `i.setRecordatorio24h(true)` (líneas 179-192).
**Di:** «La regla dice "una sola vez". Para eso, cada inscripción guarda en la base de datos si ya recibió cada recordatorio. Aunque la tarea se ejecute muchas veces, no repite avisos.»

**7. Demo: Iván.** **Logout** → login como **Iván (cortar)**:
```json
{"email":"ivan@alumnos.es","password":"Estudiante1234!"}
```
`GET /api/v1/notificaciones` → **Execute**. Señala **un `RECORDATORIO_24H`** y **un `RECORDATORIO_1H`**.
**Di:** «Iván tiene plaza en el evento 2, que empezaba en menos de una hora. Aunque la tarea se haya ejecutado varias veces, tiene exactamente un recordatorio de cada tipo.»

> No uses a Hugo para esto: por un fallo de los datos de prueba le sale el recordatorio de 24 h repetido.

---

## Clip 5 · RN-08, RN-09 y RN-10: después del evento (2 min)

**1. Código.** `InscripcionService.java` → **`pasarLista()`**: la llamada a `exigirGestor()` (línea 127) y el `if` de «solo con plaza» (132-134).
**Di:** «La RN-08: pasar lista solo lo puede hacer el organizador de ese evento o un administrador. No basta con ser organizador: tiene que ser su evento, y eso lo compruebo aquí. Además, solo se pasa lista a quien tenía plaza, porque quien estaba en espera no podía ir.»

**2. Demo: pasar lista → 200.** **Logout** → login como **Marcos (cortar)**:
```json
{"email":"marcos@schoolevents.es","password":"Organizador1234!"}
```
`PATCH /api/v1/eventos/{id}/inscripciones/{inscripcionId}/asistencia` → `id` = **9**, `inscripcionId` = **24** → body:
```json
{"asistencia":"CONFIRMADA"}
```
→ **Execute** → **200**.
**Di:** «Marcos organiza el evento 9, que ya ha empezado, y confirma la asistencia de un alumno: 200.»

**3. Código.** `PublicacionService.java` → **`crear()`**: el `if` del estado FINALIZADO (líneas 70-72) y el de organizador / asistencia confirmada (74-79).
**Di:** «La RN-09 son los resultados. Lucía quería subir fotos y resultados después del evento, pero solo los organizadores y los alumnos que asistieron de verdad. Así que solo se publica en eventos finalizados, y solo si eres el organizador o tienes la asistencia confirmada. El texto va de 1 a 2.000 caracteres y caben hasta 10 fotos.»

**4. Demo: Ana publica → 201.** **Logout** → login como **Ana (cortar)** → **publicacion-controller** → `POST /api/v1/eventos/{id}/publicaciones` → `id` = **7** → body:
```json
{"texto":"¡Qué gran jornada!"}
```
→ **Execute** → **201**.
**Di:** «Ana asistió a la olimpiada del evento 7, que ya ha terminado. Puede publicar: 201.»

**5. Demo: Hugo no puede → 403.** **Logout** → login como **Hugo (cortar)** → la misma petición (`id` = **7**, mismo texto) → **403**.
**Di:** «Hugo no fue, así que no puede publicar: 403.»

**6. Demo: texto vacío → 400.** Sigues como Hugo, la misma petición con:
```json
{"texto":""}
```
→ **400**.
**Di:** «Y un texto vacío ni siquiera llega al servicio: lo para la validación del DTO con un 400.»

**7. Código.** `InscripcionRepository.java` → consulta **`participacionPorCategoriaYCurso`** (líneas 62-75). Señala el `WHERE`.
**Di:** «Por último, la RN-10. La dirección quiere saber cuánta participación hay por categoría y por curso. Solo cuento la asistencia confirmada en eventos finalizados, porque un "me interesa" o un "asistiré" sin ir no es participar de verdad. Esta consulta agrupa con GROUP BY y devuelve directamente DTOs.»

**8. Demo: el informe → 200.** **Logout** → login como **admin (cortar)**:
```json
{"email":"admin@schoolevents.es","password":"Admin1234!"}
```
**informe-controller** → `GET /api/v1/informes/participacion` → **Try it out** → `desde` = `2026-01-01`, `hasta` = `2027-12-31` → **Execute** → **200**. Señala `porCategoriaYCurso` y `porMes`.
**Di:** «Como administrador veo el informe: participación por categoría y curso, y por mes. Si lo pide un organizador, da 403: solo la dirección puede verlo.»

---

## Clip 6 · Cierre (30 s)

**Pantalla:** el PDF, apartado **7.5** (o la tabla de `docs/reglas-negocio.md`).
**Di:** «Resumiendo: las diez reglas de negocio están en la capa de servicio. La base de datos las refuerza con restricciones, como el UNIQUE de una inscripción por persona o el CHECK de las fechas. Y cada vez que una regla no se cumple, la API responde con el código HTTP adecuado.»

**Pantalla:** Swagger, con la lista de endpoints plegada.
**Di:** «Así se resuelve el problema de Lucía: nadie se pasa del aforo, nadie se apunta fuera de plazo, la lista de espera funciona sola y nadie se queda sin enterarse de un cambio. Gracias.»

---

## Chuleta rápida de resultados esperados

| Clip | Usuario | Petición | Debe salir |
|---|---|---|---|
| 2 | Lucía | `POST /eventos` (torneo) | 201 BORRADOR |
| 2 | Lucía | `POST /eventos` (11:00-12:00) | 409 |
| 2 | Lucía | `POST /eventos` (aforo 500) | 422 |
| 2 | Lucía | `PATCH /eventos/13/estado` PUBLICADO ×2 | 200, luego 422 |
| 2 | sin token | `GET /eventos/6` | 404 |
| 3 | Hugo | `POST /eventos/3/inscripciones` | 403 |
| 3 | Hugo | `POST /eventos/4/inscripciones` | 422 |
| 3 | Hugo | `POST /eventos/10/inscripciones` | 200 |
| 3 | Lucía | `GET /eventos/3/inscripciones` | 3 ACTIVA + 2 EN_ESPERA |
| 3 | Ana | `DELETE /eventos/3/inscripciones/me` | 204 |
| 3 | Lucía | `GET /eventos/3/inscripciones` | Diego ACTIVA |
| 4 | Lucía | `PUT /eventos/10` | 200 + `cambios` |
| 4 | Ana | `GET /notificaciones` | EVENTO_MODIFICADO |
| 4 | Iván | `GET /notificaciones` | 1 RECORDATORIO_24H + 1 RECORDATORIO_1H |
| 5 | Marcos | `PATCH /eventos/9/inscripciones/24/asistencia` | 200 |
| 5 | Ana | `POST /eventos/7/publicaciones` | 201 |
| 5 | Hugo | `POST /eventos/7/publicaciones` | 403 (texto vacío: 400) |
| 5 | Admin | `GET /informes/participacion` | 200 |

## Si algo falla

| Te sale | Por qué | Qué hacer |
|---|---|---|
| **401** | No has puesto el token o ha caducado | Login otra vez y **Authorize** |
| **500** en todo | Has borrado el esquema con la app arrancada | Para la app y arráncala otra vez |
| **403** donde esperabas otra cosa | Estás con el usuario equivocado | **Authorize → Logout** y login con el correcto |
| El torneo da **409** al crearlo la primera vez | Ya lo creaste en una prueba anterior | Haz el reset del apartado 0.3 |
| Diego no está en la lista o Ana ya no tiene plaza | Ya hiciste la demo antes | Reset del apartado 0.3 |
| Iván no tiene recordatorios | Aún no ha pasado el cuarto de hora | Espera al siguiente :00, :15, :30 o :45 |

## Montaje final
1. Abre **Clipchamp** (viene con Windows 11) → **Crear un vídeo nuevo**.
2. Arrastra los 6 clips en orden a la línea de tiempo.
3. Con la herramienta de **dividir** (tijeras) corta las partes marcadas como (cortar) y bórralas.
4. **Exportar → 1080p**. Antes de entregarlo, míralo entero una vez.
