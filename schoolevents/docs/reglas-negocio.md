# Dónde están las reglas de negocio — SchoolEvents

Mapa de cada regla del enunciado (sección **7.5 RN-01 a RN-10** del caso SchoolEvents y reglas de las
secciones comunes **2 y 3**) al sitio exacto del código donde se cumple.

> Las rutas son relativas a la raíz del proyecto. `J/` = `src/main/java/es/safareyes/schoolevents/`.
> Los números de línea corresponden a la versión actual del código.

**Cómo se traduce cada regla en un código HTTP** (`J/Excepciones/GlobalExceptionHandler.java`, líneas 35-57):

| Excepción lanzada en el servicio | Código |
|---|---|
| `RecursoNoEncontradoException` | 404 |
| `AccesoProhibidoException` | 403 |
| `ConflictoException` | 409 |
| `ReglaNegocioException` | 422 |
| Validación de DTO (`@Valid`, `@RangoFechasEvento`) | 400 |

---

## 1. Reglas de negocio del caso (RN-01 a RN-10)

### RN-01 · Fechas, aforo y solapamiento de lugar
> Fin posterior al inicio; fecha límite ≤ inicio; aforo del evento ≤ aforo del lugar; no hay dos eventos no cancelados solapados en el mismo lugar (409).

| Parte de la regla | Dónde | Resultado |
|---|---|---|
| Fin posterior al inicio | `J/Validadores/RangoFechasEventoValidator.java` L16-20 (anotación `@RangoFechasEvento` en `J/DTO/EventoRequestDTO.java` L9) | 400 |
| Fecha límite ≤ inicio | `J/Validadores/RangoFechasEventoValidator.java` L21-26 | 400 |
| Aforo del evento ≤ aforo del lugar | `J/service/EventoService.java` → `validarAforoYSolape()` L199-202 | 422 |
| Sin solapes en el mismo lugar | `J/service/EventoService.java` → `validarAforoYSolape()` L203-205, usando la consulta `J/Repositorios/EventoRepository.java` → `contarSolapamientos()` L46-54 (`inicio < :fin AND fin > :inicio`, excluye cancelados y el propio evento) | 409 |
| Se aplica al crear y al editar | `EventoService.crear()` L89 y `EventoService.editar()` L113 | — |
| Extra: no bajar el aforo por debajo de las plazas ocupadas | `EventoService.editar()` L114-116 | 422 |
| Respaldo en BD | `src/main/resources/schema.sql` L55-56 (`ck_evento_fechas`, `ck_evento_limite`), L22 y L47 (aforos > 0) | — |

### RN-02 · Estados del evento y visibilidad
> BORRADOR → PUBLICADO → FINALIZADO y BORRADOR | PUBLICADO → CANCELADO. Los estudiantes solo ven PUBLICADO y FINALIZADO.

| Parte de la regla | Dónde |
|---|---|
| Se crea siempre en BORRADOR | `J/service/EventoService.java` → `crear()` L93 |
| Transiciones válidas (si no, 422) | `J/service/EventoService.java` → `cambiarEstado()` L141-146 |
| No publicar un evento ya terminado | `EventoService.cambiarEstado()` L147-149 |
| Solo se editan BORRADOR o PUBLICADO | `EventoService.editar()` L104-106 |
| PUBLICADO → FINALIZADO automático | `EventoService.finalizarEventosTerminados()` L161-164 → `J/Repositorios/EventoRepository.java` → `cambiarEstadoTerminados()` L73-78 (UPDATE masivo `@Modifying`) |
| Visibilidad en el listado | `J/Repositorios/EventoSpecifications.java` → `visiblePara()` L33-44 (público/estudiante: PUBLICADO y FINALIZADO; organizador: además los suyos; admin: todo) |
| Visibilidad en el detalle y publicaciones | `J/Modelos/Evento.java` → `esVisiblePara()` L81-86, usado en `EventoService.detalle()` L76-78 y `PublicacionService.listar()` L94-96 (un borrador ajeno devuelve 404) |
| Visibilidad en el calendario | `J/Repositorios/EventoRepository.java` → `calendarioDelMes()` L65 (`estado IN ('PUBLICADO','FINALIZADO')`) |
| Estados válidos en BD | `schema.sql` L49 |

### RN-03 · Eventos restringidos por curso
> Si un evento tiene cursos asignados, solo se inscriben estudiantes de esos cursos (403). Sin cursos, abierto a todo el centro.

| Parte de la regla | Dónde |
|---|---|
| Comprobación del curso → 403 | `J/service/InscripcionService.java` → `inscribir()` L47-52 |
| Filtro «eventos de mi curso + abiertos» | `J/Repositorios/EventoSpecifications.java` → `curso()` L62-73 |
| Estudiante siempre con curso; personal sin curso (relación opcional) | `schema.sql` L33 y L36 (`ck_estudiante_con_curso`) |
| Relación N:M evento-curso | `schema.sql` L60-63 (tabla `eventos_cursos`) |

### RN-04 · Cuándo se admiten inscripciones
> No hay inscripciones en eventos cancelados, finalizados o pasada la fecha límite (422). Una inscripción por persona y evento; cambiar de «me interesa» a «asistiré» actualiza la existente.

| Parte de la regla | Dónde |
|---|---|
| Borradores no existen para el estudiante → 404 | `J/service/InscripcionService.java` → `inscribir()` L41-43 |
| Solo PUBLICADO (cancelado/finalizado → 422) | `InscripcionService.inscribir()` L55-57 |
| Fecha límite (si no hay, el inicio) → 422 | `InscripcionService.inscribir()` L58-62 |
| Una por persona y evento; repetir no cambia nada; cambiar de tipo actualiza la misma fila (200 en vez de 201) | `InscripcionService.inscribir()` L64-70 y `J/Controladores/InscripcionController.java` L28 |
| Respaldo en BD | `schema.sql` L77 (`uq_inscripcion UNIQUE (evento_id, usuario_id)`) |

### RN-05 · Aforo, lista de espera y promoción automática
> «Asistiré» ocupa plaza; con aforo completo queda EN_ESPERA con su posición; al borrarse alguien con plaza promociona el primero y se le notifica.

| Parte de la regla | Dónde |
|---|---|
| Bloqueo de la fila del evento para no pasarse del aforo con peticiones simultáneas | `InscripcionService.inscribir()` L40 → `EventoRepository.findByIdConBloqueo()` L40 |
| ACTIVA o EN_ESPERA según plazas | `J/service/InscripcionService.java` → `inscribir()` L80-86 |
| Plazas ocupadas = ASISTIRE + ACTIVA | `InscripcionService.ocupadas()` L200-202 |
| Posición en la lista de espera | `InscripcionService.respuesta()` L205-213 |
| Borrarse libera plaza y promociona | `InscripcionService.borrarse()` L95-108 |
| Cambiar de «asistiré» a «me interesa» también libera plaza | `InscripcionService.inscribir()` L71-72 y L88-90 |
| Promoción por orden de llegada + notificación `PLAZA_OBTENIDA` | `InscripcionService.promoverListaEspera()` L146-165 |
| Si se aumenta el aforo al editar, también promociona | `EventoService.editar()` L131 |
| Solo «asistiré» puede estar en espera (BD) | `schema.sql` L78 (`ck_espera_solo_asistire`) |

### RN-06 · Historial de cambios y avisos
> Cambiar inicio, fin o lugar de un evento publicado guarda el cambio (campo, valor anterior, valor nuevo, fecha, autor) y notifica a todos los inscritos. Cancelar también notifica.

| Parte de la regla | Dónde |
|---|---|
| Guardar valores anteriores | `J/service/EventoService.java` → `editar()` L108-110 |
| Registrar cada campo cambiado (solo si el evento está PUBLICADO) | `EventoService.editar()` L119-123 → `registrar()` L215-228 |
| Notificar a los inscritos `EVENTO_MODIFICADO` | `EventoService.editar()` L124-128 |
| Notificar al cancelar `EVENTO_CANCELADO` | `EventoService.cambiarEstado()` L151-154 |
| A quién se avisa (todos los inscritos menos el autor) | `J/service/NotificacionService.java` → `notificarInscritos()` L41-50 |
| Entidad del historial | `J/Modelos/CambioEvento.java`; el historial se devuelve en el detalle: `EventoService.detalle()` L79-81 |

### RN-07 · Recordatorios 24 h y 1 h, una sola vez
| Parte de la regla | Dónde |
|---|---|
| Lógica de recordatorios (solo inscripciones con plaza) | `J/service/InscripcionService.java` → `enviarRecordatorios()` L171-196 |
| «Una sola vez»: marcas `recordatorio24h` / `recordatorio1h` guardadas en BD | `InscripcionService.enviarRecordatorios()` L179-192 |
| Quién la ejecuta (cron en `application.yml`, cada 15 min) | `J/Tareas/TareasProgramadas.java` L19-27 |

### RN-08 · Pasar lista
> Solo el organizador del evento o un administrador, y solo de inscripciones con plaza.

| Parte de la regla | Dónde |
|---|---|
| Rol por método (`@PreAuthorize` ORGANIZADOR/ADMIN) | `J/Controladores/InscripcionController.java` L57-58 |
| Propiedad: organizador del evento o admin → 403 | `J/service/InscripcionService.java` → `pasarLista()` L127 → `exigirGestor()` L215-219 → `Evento.esGestionadoPor()` (`J/Modelos/Evento.java` L76-78) |
| Solo inscripciones con plaza → 422 | `InscripcionService.pasarLista()` L132-134 |
| Extra: solo en eventos PUBLICADO/FINALIZADO ya empezados | `InscripcionService.pasarLista()` L135-140 |
| Ver inscritos solo el organizador/admin | `InscripcionService.listarPorEvento()` L119 |

### RN-09 · Publicar resultados
> Solo en eventos FINALIZADO, por su organizador o por estudiantes con asistencia confirmada. Texto de 1 a 2.000 caracteres y hasta 10 fotos.

| Parte de la regla | Dónde |
|---|---|
| Solo eventos FINALIZADO → 422 | `J/service/PublicacionService.java` → `crear()` L70-72 |
| Organizador/admin o asistente CONFIRMADO → si no, 403 | `PublicacionService.crear()` L74-79 |
| Texto 1-2.000 caracteres → 400 | `J/DTO/PeticionesDTO.java` L18 (`@NotBlank @Size(max = 2000)`) y `schema.sql` L95 |
| Máximo 10 fotos → 422 | `PublicacionService.subirFoto()` L107-110 (`MAX_FOTOS` L34) |
| Solo el autor sube fotos → 403 | `PublicacionService.subirFoto()` L104-106 |
| Aviso `NUEVOS_RESULTADOS` a los inscritos | `PublicacionService.crear()` L85-87 |

### RN-10 · Informes de participación
> Solo cuentan asistencia confirmada en eventos FINALIZADO.

| Parte de la regla | Dónde |
|---|---|
| Servicio del informe (y `hasta ≥ desde`, si no 422) | `J/service/InformeService.java` → `participacion()` L200-215 |
| Por categoría y curso (JPQL + `SELECT new ParticipacionDto`) | `J/Repositorios/InscripcionRepository.java` → `participacionPorCategoriaYCurso()` L62-75 (filtros `estado = FINALIZADO` y `asistencia = CONFIRMADA`) |
| Serie mensual (SQL nativo con `DATE_TRUNC`) | `InscripcionRepository.participacionMensual()` L77-88 (`WHERE e.estado = 'FINALIZADO' AND i.asistencia = 'CONFIRMADA'`) |
| Solo ADMIN | `J/Controladores/InformeController.java` L19 (`@PreAuthorize("hasRole('ADMIN')")`) |

---

## 2. Reglas de las secciones comunes (2 y 3 del enunciado)

### Seguridad, roles y propiedad del recurso (3.5)
| Regla | Dónde |
|---|---|
| Rutas públicas (Swagger, auth, consultas GET, fotos) y resto autenticado; CSRF desactivado; sin sesión | `J/Seguridad/SecurityConfig.java` L28-41 |
| Roles por método (`@PreAuthorize`) | `J/Controladores/EventoController.java` L33, 57, 64, 71 · `InscripcionController.java` L27, 36, 43, 49, 57 · `PublicacionController.java` L27, 40 · `InformeController.java` L19 |
| Registro siempre con rol ESTUDIANTE; email y username únicos (409); contraseña con BCrypt | `J/service/AuthService.java` L30-42 y `SecurityConfig.passwordEncoder()` L46-49 |
| Propiedad: solo el organizador del evento o un admin edita/cambia estado/ve inscritos/pasa lista | `Evento.esGestionadoPor()` L76-78, usado en `EventoService.exigirGestor()` L209-213 e `InscripcionService.exigirGestor()` L215-219 |
| Propiedad: cada persona solo ve y marca sus notificaciones | `J/service/NotificacionService.java` → `listar()` L53-57 (filtra por destinatario) y `marcarLeida()` L64-67 (403 si es ajena) |
| Propiedad: cada estudiante solo ve su agenda | `InscripcionService.agenda()` L111-114 |

### Ficheros e imágenes (3.7)
| Regla | Dónde |
|---|---|
| Fichero vacío → 400 | `PublicacionService.subirFoto()` L113-115 |
| Más de 5 MB → 413 | `PublicacionService.subirFoto()` L116-118 · `application.yml` (`max-file-size: 5MB`) · `GlobalExceptionHandler` L75-79 |
| Solo JPEG/PNG/WebP (tipo + contenido real) → 415 | `PublicacionService.subirFoto()` L119-131 y `firmaCorrecta()` L198-206 |
| Nombre en disco = UUID, nunca el original | `PublicacionService.subirFoto()` L134-139 |
| BD guarda solo metadatos | `PublicacionService.subirFoto()` L140-149 · `schema.sql` L100-109 |
| Orden de la foto = el mayor existente + 1 (no se repite tras un borrado) | `PublicacionService.subirFoto()` L147-148 |
| Borrar una foto borra también el fichero; solo su autor o un admin (403) | `J/service/PublicacionService.java` → `borrarFoto()` L177-196 |
| Descarga pública con su Content-Type y sin salir de la carpeta | `PublicacionService.descargar()` L155-164 |

### Tareas programadas y notificaciones (3.8)
| Regla | Dónde |
|---|---|
| Cron configurable en `application.yml` (`app.scheduling.cron`) | `J/Tareas/TareasProgramadas.java` L19 |
| La tarea no tiene lógica: llama a servicios | `TareasProgramadas.ejecutar()` L20-27 |
| Idempotente: recordatorios marcados en BD; el UPDATE de FINALIZADO solo afecta a PUBLICADO | `InscripcionService.enviarRecordatorios()` L179-192 · `EventoRepository.cambiarEstadoTerminados()` L73-78 |
| Creación de notificaciones | `NotificacionService.notificar()` L29-39 |

### Arquitectura (2.2)
- Toda la lógica de negocio anterior está en `J/service/`; los controladores solo reciben/devuelven DTOs.
- Las operaciones que escriben llevan `@Transactional` (p. ej. `EventoService` L86, L100, L135, L160).

---

## 3. Endpoints añadidos del proyecto original (fuera de los 16 del enunciado)

Mantenimiento que tenía el proyecto original (`SchoolEvents-master`), adaptado a `/api/v1`, a las entidades
actuales y a la seguridad por roles. La entidad `Requisitos` del original aquí es el campo `requisitos` de `Evento`.

| Endpoint | Rol | Controlador |
|---|---|---|
| `GET /api/v1/cursos`, `GET /api/v1/cursos/{id}` | Público (hace falta el id del curso para registrarse) | `J/Controladores/CursoController.java` |
| `POST /api/v1/cursos`, `DELETE /api/v1/cursos/{id}` | ADMIN | `CursoController.java` |
| `GET /api/v1/lugares/{id}` | ORGANIZADOR, ADMIN | `J/Controladores/LugarController.java` |
| `POST /api/v1/lugares`, `DELETE /api/v1/lugares/{id}` | ADMIN | `LugarController.java` |
| `GET /api/v1/usuarios/me` | Autenticado (solo su perfil) | `J/Controladores/UsuarioController.java` |
| `GET /api/v1/usuarios` (paginado), `GET /api/v1/usuarios/{id}`, `POST /api/v1/usuarios`, `DELETE /api/v1/usuarios/{id}` | ADMIN | `UsuarioController.java` |
| `GET /api/v1/eventos/{id}/fotos` | Público (si el evento es visible) | `J/Controladores/FotoController.java` |
| `DELETE /api/v1/fotos/{id}` | Autor de la publicación o ADMIN | `FotoController.java` |

| Regla | Dónde | Código |
|---|---|---|
| Nombre de curso único | `J/service/CatalogoService.java` → `crearCurso()` L47-56 | 409 |
| No se borra un curso con estudiantes o con eventos restringidos a él | `CatalogoService.borrarCurso()` L60-70 | 409 |
| Nombre de lugar único; aforo > 0 | `CatalogoService.crearLugar()` L80-91 · `J/DTO/PeticionesDTO.java` (`NuevoLugar`, `@Positive`) | 409 / 400 |
| No se borra un lugar con eventos | `CatalogoService.borrarLugar()` L95-102 | 409 |
| El admin crea usuarios de cualquier rol; email y username únicos | `J/service/UsuarioService.java` → `crear()` L57-87 | 409 |
| Un ESTUDIANTE necesita curso; el personal no lleva curso | `UsuarioService.crear()` L67-72 | 422 |
| No puedes borrar tu propia cuenta | `UsuarioService.borrar()` L95-97 | 422 |
| No se borra a quien organiza eventos o tiene publicaciones/cambios a su nombre | `UsuarioService.borrar()` L99-104 | 409 |
| Al borrar a un estudiante con plaza, entra el primero de la lista de espera (RN-05) | `UsuarioService.borrar()` L105-112 | — |
| Rutas públicas nuevas | `J/Seguridad/SecurityConfig.java` L36-39 | — |

