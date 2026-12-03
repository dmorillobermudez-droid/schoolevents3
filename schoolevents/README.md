# SchoolEvents · backend

> ⚠️ **Rama `sin-seguridad`: la seguridad está quitada a propósito para estudiarla.** No hay Spring Security, JWT, BCrypt
> ni control de roles: indicas quién eres con la cabecera `X-Usuario-Id` y las contraseñas se guardan en claro.
> No lo despliegues así. Para volver a montarla paso a paso, sigue [`docs/guia-seguridad.md`](docs/guia-seguridad.md).
> Lo que se describe más abajo sobre JWT y roles corresponde a la rama `master`.

API REST de eventos escolares (caso 3 del Proyecto Integrado de 2º DAM · Acceso a Datos): calendario, inscripciones con
aforo y lista de espera, avisos de cambios, recordatorios, resultados y fotos.

**Estructura (la de tu proyecto original):** `Modelos` (entidades) · `Repositorios` · `DTO` (+ `Mapeador` de MapStruct) · `service` · `Controladores` · `Seguridad` · `Excepciones` · `Validadores` · `Tareas` · `config`.

**Stack:** Java 21 · Spring Boot 3.5 · PostgreSQL 16 · Spring Data JPA · Lombok · MapStruct · Spring Security + JWT · `@Scheduled` · springdoc.

> ⚠️ **Estado de verificación:** el código se ha escrito y revisado a mano, pero **no se ha podido compilar ni ejecutar**
> en el entorno donde se generó (sin acceso a Maven Central). Antes de entregar, ejecuta `./mvnw clean verify` y
> `docker compose up -d` + `./mvnw spring-boot:run` y corrige lo que aparezca. Ver «Pendiente de verificar» al final.

## Arrancar
```bash
cp .env.example .env          # cambia DB_PASSWORD y JWT_SECRET (≥ 32 caracteres)
docker compose up -d          # PostgreSQL 16
export $(grep -v '^#' .env | xargs)      # en Windows PowerShell: define las variables a mano
./mvnw spring-boot:run        # o: -Dspring-boot.run.profiles=dev  (cron cada minuto)
```
- Swagger UI: <http://localhost:8080/swagger-ui.html> (botón *Authorize*: pega el token de `/auth/login`).
- `schema.sql` y `data.sql` se ejecutan al arrancar (idempotentes). Para reiniciar los datos: `docker compose down -v`.
- Hibernate está en `ddl-auto=validate`: el esquema lo manda `schema.sql`.

### Variables de entorno
| Variable | Descripción | Por defecto |
|---|---|---|
| `DB_PASSWORD` | contraseña de PostgreSQL | **obligatoria** |
| `JWT_SECRET` | clave HMAC del JWT (≥ 32 caracteres) | **obligatoria** |
| `DB_USER` / `DB_NAME` / `DB_URL` | acceso a la BD | `schoolevents` / `schoolevents` / `jdbc:postgresql://localhost:5432/schoolevents` |
| `STORAGE_DIR` | carpeta de las fotos (excluida de Git) | `./uploads` |

## Usuarios de prueba
| Rol | Email | Contraseña |
|---|---|---|
| ADMIN | `admin@schoolevents.es` | `Admin1234!` |
| ORGANIZADOR | `lucia@schoolevents.es` (evento 1, 3, 4, 6, 7, 10, 12) · `marcos@schoolevents.es` (2, 5, 8, 9, 11) | `Organizador1234!` |
| ESTUDIANTE | `ana@alumnos.es` (2º Bach.), `hugo@alumnos.es` (1º Bach.), `ivan@alumnos.es` (4º ESO), `leo@alumnos.es` (3º ESO)… | `Estudiante1234!` |

## Casos límite incluidos en `data.sql`
| Evento | Para probar |
|---|---|
| 1 Feria de Ciencias | empieza en ~23 h → recordatorio de 24 h |
| 2 Torneo fútbol sala | empieza en ~50 min → recordatorio de 1 h |
| 3 Charla orientación | **aforo 3 completo + 2 en lista de espera**, solo 2º Bachillerato (403 para otros cursos). Borra a `ana@alumnos.es` y entra `diego` |
| 4 Noche de teatro | **fecha límite ya pasada** → 422 |
| 5 Taller de robótica | CANCELADO → 422 / invisible para estudiantes |
| 6 Festival de música | BORRADOR → 404 para estudiantes |
| 7 Olimpiada, 8 Jornada solidaria | FINALIZADO con asistencia y resultados (informes, publicar) |
| 9 Torneo baloncesto | PUBLICADO pero ya terminado → la tarea lo pasa a FINALIZADO; sirve para pasar lista |
| 11 Cinefórum | solo cursos de la ESO |
| 12 Mercadillo | sin aforo (ilimitado) |

## Diagrama E/R
```mermaid
erDiagram
    CURSOS ||--o{ USUARIOS : "curso (opcional)"
    USUARIOS ||--o{ EVENTOS : organiza
    CATEGORIAS ||--o{ EVENTOS : clasifica
    LUGARES ||--o{ EVENTOS : alberga
    EVENTOS }o--o{ CURSOS : "eventos_cursos"
    USUARIOS ||--o{ INSCRIPCIONES : tiene
    EVENTOS ||--o{ INSCRIPCIONES : recibe
    EVENTOS ||--o{ CAMBIOS_EVENTO : historial
    USUARIOS ||--o{ CAMBIOS_EVENTO : autor
    EVENTOS ||--o{ PUBLICACIONES : tiene
    USUARIOS ||--o{ PUBLICACIONES : escribe
    PUBLICACIONES ||--o{ FOTOS_PUBLICACION : contiene
    USUARIOS ||--o{ NOTIFICACIONES : recibe
```
Análisis completo en [`docs/analisis.md`](docs/analisis.md).

## Endpoints (22)
| Método | Ruta | Roles |
|---|---|---|
| POST | `/api/v1/auth/registro` | público (crea ESTUDIANTE) |
| POST | `/api/v1/auth/login` | público |
| GET | `/api/v1/eventos` (filtros: `texto, categoriaId, cursoId, estado, desde, hasta`, paginado) | público |
| GET | `/api/v1/eventos/calendario?mes=&anio=` | público |
| GET | `/api/v1/eventos/{id}` | público |
| POST | `/api/v1/eventos` | ORGANIZADOR, ADMIN |
| PUT | `/api/v1/eventos/{id}` | ORGANIZADOR (propio), ADMIN |
| PATCH | `/api/v1/eventos/{id}/estado` | ORGANIZADOR (propio), ADMIN |
| GET | `/api/v1/categorias` | público |
| GET | `/api/v1/lugares` | ORGANIZADOR, ADMIN |
| POST | `/api/v1/eventos/{id}/inscripciones` | ESTUDIANTE |
| DELETE | `/api/v1/eventos/{id}/inscripciones/me` | ESTUDIANTE |
| GET | `/api/v1/usuarios/me/eventos` | ESTUDIANTE |
| GET | `/api/v1/eventos/{id}/inscripciones` | ORGANIZADOR (propio), ADMIN |
| PATCH | `/api/v1/eventos/{id}/inscripciones/{inscripcionId}/asistencia` | ORGANIZADOR (propio), ADMIN |
| POST | `/api/v1/eventos/{id}/publicaciones` | ORGANIZADOR (propio) / ESTUDIANTE (asistente) / ADMIN |
| GET | `/api/v1/eventos/{id}/publicaciones` | público |
| POST | `/api/v1/publicaciones/{id}/fotos` (multipart, campo `archivo`) | autor de la publicación |
| GET | `/api/v1/fotos/{id}` | público |
| GET | `/api/v1/notificaciones?leida=` | autenticado (propias) |
| PATCH | `/api/v1/notificaciones/{id}/leida` | autenticado (propia) |
| GET | `/api/v1/informes/participacion?desde=&hasta=` | ADMIN |

## Seguridad
- JWT sin estado (60 min) y BCrypt. Rutas públicas en `SecurityConfig`; el rol de cada método lo marca `@PreAuthorize` en los controladores.
- **Propiedad del recurso:** solo el organizador (o admin) edita, publica, cancela su evento, ve sus inscritos y pasa lista (`Evento.esGestionadoPor`);
  cada persona solo marca **sus** notificaciones; solo el autor sube fotos a su publicación.
- Errores 401/403 y los de los controladores usan el mismo formato `ProblemDetail`.

## Reglas de negocio → dónde están
| Regla | Dónde |
|---|---|
| Fechas coherentes | validador propio `@RangoFechasEvento` |
| Aforo ≤ lugar (422) y sin solapes en el lugar (409) | `EventoService.validarAforoYSolape` |
| Estados BORRADOR → PUBLICADO → FINALIZADO / CANCELADO | `EventoService.cambiarEstado` y la tarea programada |
| Curso permitido (403), plazo y estado (422) | `InscripcionService.inscribir` |
| Aforo completo → lista de espera, promoción automática | `InscripcionService.inscribir / promoverListaEspera` |
| Historial de cambios y avisos | `EventoService.editar` |
| Recordatorios 24 h y 1 h (una sola vez) | `InscripcionService.enviarRecordatorios` |
| Pasar lista | `InscripcionService.pasarLista` |
| Resultados solo en FINALIZADO | `PublicacionService.crear` |
| Informe: solo asistencia CONFIRMADA en FINALIZADO | `InscripcionRepository.participacionPorCategoriaYCurso` |

## Consultas (Q1–Q8)
| Formato | Dónde |
|---|---|
| Q1 derivadas | `UsuarioRepository.findByEmail / existsByEmail / existsByUsername`; `EventoRepository.findByEstadoAndFechaInicioBetweenOrderByFechaInicioAsc`; `InscripcionRepository.findByUsuarioIdAndEventoId, countBy…, findFirstBy…OrderBy…, …LessThan, existsBy…, findByUsuarioIdOrderByEventoFechaInicioAsc`; `CambioEventoRepository.findByEventoIdOrderByFechaDesc`; `FotoRepository.countByPublicacionId`; `NotificacionRepository.findByDestinatarioId[AndLeida]` |
| Q2 JPQL | `EventoRepository.contarSolapamientos` (COUNT), `InscripcionRepository.findConPlaza` (JOIN FETCH), `participacionPorCategoriaYCurso` (JOIN + GROUP BY) |
| Q3 SQL nativo | `EventoRepository.calendarioDelMes` (EXTRACT, TO_CHAR), `InscripcionRepository.participacionMensual` (DATE_TRUNC, COALESCE) |
| Q4 UPDATE | `EventoRepository.cambiarEstadoTerminados` (`@Modifying`) |
| Q5 proyecciones | interfaces `CalendarioView` y `MesView`; record con `SELECT new` (`ParticipacionDto`) |
| Q6 paginación | `Page/Pageable` en eventos, inscritos y notificaciones |
| Q7 filtros dinámicos | `EventoSpecifications` |
| Q8 sin N+1 | `@EntityGraph` en `findAll(spec)`, `findDetalleById`, inscritos, agenda y `PublicacionRepository` |

## Tarea programada y notificaciones
`Tareas/TareasProgramadas` (cron en `application.yml`, `app.scheduling.cron`): envía recordatorios y pasa a FINALIZADO los eventos terminados. Ver [`docs/tareas.md`](docs/tareas.md).
Notificaciones: evento modificado, cancelado, plaza obtenida, recordatorio 24 h / 1 h y nuevos resultados.

## Pruebas
- `./mvnw test`: pruebas sin base de datos (JWT).
- Colección Postman en [`postman/`](postman/SchoolEvents.postman_collection.json): guarda el token de cada rol y cubre 400/401/403/404/409/413/415/422.

## Pendiente de verificar
Este código **no se ha podido compilar ni ejecutar** donde se generó (sin acceso a Maven Central). Ejecuta `./mvnw clean verify` y arranca la app;
si algo falla, copia el error y se corrige. Puntos más probables: mapeos de MapStruct, SQL nativo y `data.sql` (usa `pgcrypto`).
