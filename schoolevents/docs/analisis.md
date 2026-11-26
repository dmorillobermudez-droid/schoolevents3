# Análisis · SchoolEvents

Fuente: reunión de requisitos con Lucía (presidenta del consejo estudiantil).

## Sustantivos → entidades
| Entidad | Tabla | Atributos principales |
|---|---|---|
| Usuario | `usuarios` | nombre, apellidos, username (único), email (único), password (BCrypt), rol, curso (opcional) |
| Curso | `cursos` | nombre (único) |
| Categoría | `categorias` | nombre, **icono**, **color** (#RRGGBB) — requisito visual traducido a datos |
| Lugar | `lugares` | nombre (único), aforo |
| Evento | `eventos` | título, descripción, requisitos, inicio, fin, fecha límite (opcional), aforo (opcional), estado, categoría, lugar, organizador |
| Inscripción | `inscripciones` | usuario, evento, tipo (ME_INTERESA/ASISTIRE), estado (ACTIVA/EN_ESPERA), asistencia, fecha de solicitud, indicadores de recordatorio |
| CambioEvento | `cambios_evento` | evento, campo, valor anterior, valor nuevo, fecha, autor |
| Publicación | `publicaciones` | evento, autor, texto (1–2000), fecha |
| FotoPublicacion | `fotos_publicacion` | publicación, nombre original, clave en disco (UUID), tipo, tamaño, orden |
| Notificación | `notificaciones` | destinatario, tipo, mensaje, recurso, recursoId, leída, fecha |

## Relaciones
- Evento **N:1** Categoría, Lugar y Usuario (organizador).
- Evento **N:M** Curso → `eventos_cursos` (sin filas = abierto a todo el centro).
- Usuario **N:M** Evento → a través de `inscripciones` (tabla con atributos), `UNIQUE(evento, usuario)`.
- Usuario **N:1** Curso **opcional** (`curso_id` admite NULL; obligatorio solo para ESTUDIANTE mediante `CHECK`).
- Evento **1:N** CambioEvento, Publicación. Publicación **1:N** FotoPublicacion. Usuario **1:N** Notificación.

## Reglas que afectan a los datos
- `CHECK (fecha_fin > fecha_inicio)`, `CHECK (fecha_limite <= fecha_inicio)`, `aforo > 0`, estados y tipos válidos.
- Una inscripción por persona y evento; solo «asistiré» puede estar EN_ESPERA (`ck_espera_solo_asistire`).
- Sin solapes en un lugar: se valida en el servicio con una consulta JPQL (una restricción de exclusión por rangos
  también sería posible con `btree_gist`, pero excluiría los eventos cancelados con una condición parcial más compleja).
- Aforo del evento ≤ aforo del lugar (servicio).
- Idempotencia de recordatorios: columnas `recordatorio_24h` / `recordatorio_1h` en cada inscripción.

## Decisiones de diseño
- **Sin campo de «posición» en la lista de espera:** se calcula (cuántos EN_ESPERA hay antes por `fecha_solicitud`), así
  no hay que renumerar al promover (3FN: no se guarda un dato derivable).
- **Aforo y concurrencia:** `inscribir`, `borrarse` y editar el aforo toman un bloqueo pesimista de la fila del evento
  (`PESSIMISTIC_WRITE`) para que dos inscripciones simultáneas no superen el aforo.
- **Curso del estudiante** (no el del evento) es el que se usa en el informe de participación por curso.
- **`creado_en` / `actualizado_en`** en usuarios y eventos (auditoría con `@PrePersist` / `@PreUpdate`).
