# Plan de estudio — SchoolEvents

Temario: **todo el proyecto excepto modelos, repositorios, tests y base de datos**.

El documento está **en el orden en que tienes que estudiarlo**. Cada tema usa lo que aprendiste en el anterior, así que no te saltes ninguno. Cada tema termina con sus preguntas y, justo debajo, las respuestas.

> `J/` = `src/main/java/es/safareyes/schoolevents/`
> Para las líneas exactas de cada regla, ten abierto [reglas-negocio.md](reglas-negocio.md).

## Orden de estudio

| Paso | Tema | Por qué en este orden |
|---|---|---|
| 1 | Visión general | Saber qué hace la app y cómo viaja una petición antes de entrar en el código |
| 2 | Arranque y configuración | Es lo primero que se ejecuta: dependencias, `application.yml`, beans |
| 3 | Controladores y REST | Es la puerta de entrada de cada petición |
| 4 | DTOs y validación | Es lo que entra y sale por los controladores |
| 5 | Excepciones y códigos HTTP | Los servicios lanzan estas excepciones: hay que conocerlas antes |
| 6 | Seguridad | Los servicios usan el usuario del token y comprueban si el recurso es suyo |
| 7 | `AuthService` y `EventoService` | Primero el login, luego crear eventos (RN-01, RN-02, RN-06) |
| 8 | `InscripcionService` | Necesita eventos ya creados (RN-03, 04, 05, 07, 08) |
| 9 | El resto de servicios | Lo que pasa después del evento (RN-09, RN-10) y lo que añadimos |
| 10 | Tareas programadas, Swagger y repaso | Lo que une todo lo anterior |

Un tema por día, de 1 h 30 min a 2 h. Los pasos 1 y 2 son cortos y se pueden hacer el mismo día.

**Cómo estudiar cada tema**
1. **Abre los archivos del tema** en IntelliJ y léelos de arriba abajo.
2. **Pruébalo en Swagger** (http://localhost:8080/swagger-ui.html). En [guion-video.md](guion-video.md) tienes los JSON y los usuarios.
3. **Explícalo en voz alta sin mirar**, como si te lo preguntara el profesor.
4. **Contesta las preguntas tapando las respuestas** y después compruébalas.

---

## Paso 1 · Visión general

### 1.1 Qué problema resuelve
- Está en el PDF, apartado 7.1. Lucía, la presidenta del consejo estudiantil, anuncia los eventos con carteles, WhatsApp y megafonía, y la gente no se entera.
- SchoolEvents es una **API REST** que permite:
  - crear eventos;
  - inscribirse, con aforo y lista de espera;
  - avisar de cambios y enviar recordatorios;
  - publicar resultados y fotos;
  - sacar informes de participación.

### 1.2 Las capas y el camino de una petición
```
Cliente (Swagger/Postman)
   │  JSON
   ▼
Filtro de seguridad (JwtAuthFilter)  →  ¿quién eres?
   ▼
Controlador  (J/Controladores)       →  recibe, valida el DTO y llama al servicio
   ▼
Servicio     (J/service)             →  REGLAS DE NEGOCIO
   ▼
Repositorio → base de datos
   ▲
Servicio devuelve un DTO  →  Controlador  →  JSON al cliente
         (si algo falla: excepción → GlobalExceptionHandler → error JSON)
```

### 1.3 Los tres roles
| Rol | Puede |
|---|---|
| ESTUDIANTE | Inscribirse, borrarse, ver su agenda, publicar si asistió |
| ORGANIZADOR | Crear eventos y gestionar **los suyos** |
| ADMIN | Todo, además de informes y la gestión de usuarios, cursos y lugares |

### 1.4 Los códigos HTTP que vas a ver todo el rato
| Código | Significa |
|---|---|
| 200 / 201 / 204 | OK / creado / hecho sin contenido |
| 400 | Datos mal escritos (validación) |
| 401 | No sé quién eres (sin token) |
| 403 | Sé quién eres, pero no tienes permiso |
| 404 | No existe (o no puedes verlo) |
| 409 | Choca con algo que ya existe |
| 422 | Está bien escrito, pero el negocio no lo permite |

**Practica:** abre Swagger y recorre la lista de secciones (auth-controller, evento-controller…).

**Preguntas**
1. ¿Qué capa tiene las reglas de negocio?
2. ¿Qué diferencia hay entre 409 y 422?

**Respuestas**
1. El **servicio**. El controlador solo recibe y responde.
2. 409: choca con algo que ya existe (otro evento en el mismo sitio, un email repetido). 422: la petición está bien escrita, pero la regla no la permite (plazo cerrado, más plazas que el lugar).

---

## Paso 2 · Arranque y configuración

**Archivos:** `pom.xml`, `J/SchoolEventsApplication.java`, `src/main/resources/application.yml`, `application-dev.yml`, `J/config/AppConfig.java`

### 2.1 `pom.xml`: qué hace cada dependencia
| Dependencia | Para qué |
|---|---|
| `spring-boot-starter-parent` 3.5.0 | Fija las versiones compatibles de todo Spring |
| `spring-boot-starter-web` | API REST: controladores, JSON (Jackson) y Tomcat embebido en el puerto 8080 |
| `spring-boot-starter-data-jpa` | Acceso a datos (JPA/Hibernate) |
| `spring-boot-starter-validation` | `@Valid`, `@NotBlank`, `@Size`… (Bean Validation) |
| `spring-boot-starter-security` | Seguridad: filtros, `@PreAuthorize`, BCrypt |
| `postgresql` (runtime) | Driver de PostgreSQL |
| `jjwt-api / impl / jackson` | Crear y validar los tokens JWT |
| `springdoc-openapi-starter-webmvc-ui` | Swagger UI generado automáticamente |
| `lombok` | Genera getters, setters y constructores en compilación |
| `mapstruct` + `mapstruct-processor` | Genera en compilación el código que pasa de entidad a DTO |
| `lombok-mapstruct-binding` | Hace que Lombok y MapStruct funcionen juntos |
| `spring-boot-devtools` | Reinicio automático al cambiar código |

- En `maven-compiler-plugin` están los **annotation processors** (Lombok, el binding y MapStruct), que generan código al compilar.
- **Problema que resolvimos:** `ExceptionInInitializerError ... EndPosTable`. Lombok 1.18.42 no funciona con JDK 27. Se subió a 1.18.46 (propiedad `lombok.version`) y el proyecto se pasó a JDK 21.

### 2.2 `SchoolEventsApplication`
- `@SpringBootApplication` = `@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan`. Busca todas las clases con `@Component`, `@Service`, `@RestController`… en el paquete y sus subpaquetes.
- `TimeZone.setDefault("Europe/Madrid")`: todas las fechas se interpretan en hora de España.

### 2.3 `application.yml`
- **Datasource** con variables de entorno y valor por defecto: `${DB_URL:jdbc:postgresql://localhost:5432/schoolevents}`. La contraseña (`DB_PASSWORD`) **no** está en el código.
- `app.jwt.secret: ${JWT_SECRET}` y `app.jwt.expiration-minutes: 60`.
- `app.scheduling.cron: "0 0/15 * * * *"`: la tarea programada se ejecuta cada 15 minutos.
- `spring.servlet.multipart.max-file-size: 5MB`: el tamaño máximo de una foto.
- `springdoc.swagger-ui.path: /swagger-ui.html`.
- **Perfil dev** (`application-dev.yml`): sobrescribe valores, por ejemplo el cron cada minuto. Se activa con `spring.profiles.active=dev`.
- **Problema que resolvimos:** `Error starting ApplicationContext` por fallo de contraseña. Faltaba `DB_PASSWORD`; se puso en IntelliJ, en *Run configuration → Environment variables*.

### 2.4 `AppConfig`
- `@Configuration`: clase que define **beans** (objetos que gestiona Spring y que se pueden inyectar).
- `@EnableScheduling`: activa las tareas `@Scheduled` (las verás en el paso 10).
- `@EnableSpringDataWebSupport(... VIA_DTO)`: las páginas (`Page`) salen en JSON con un formato estable.
- **Bean `Clock`** (Europe/Madrid): los servicios piden la hora a este reloj en vez de llamar a `LocalDateTime.now()`.
- **Bean `OpenAPI`**: título y descripción de Swagger, y el esquema `bearerAuth`, que es lo que hace aparecer el botón **Authorize**.

**Preguntas**
3. ¿Por qué la contraseña de la BD y el secreto JWT van en variables de entorno?
4. ¿Qué es un bean y cómo llega a un servicio?
5. ¿Para qué sirve inyectar un `Clock` en vez de usar `LocalDateTime.now()`?
6. ¿Qué es un perfil de Spring?

**Respuestas**
3. Para no subir secretos al repositorio y poder usar valores distintos en cada entorno sin tocar el código.
4. Un objeto que crea y gestiona Spring. Llega al servicio por **inyección por constructor**: el campo es `final` y Lombok genera el constructor con `@RequiredArgsConstructor`.
5. Para que la hora sea controlable (en pruebas se puede fijar) y todos usen la misma zona horaria.
6. Un conjunto de configuración que se activa según el entorno. `application-dev.yml` sobrescribe valores de `application.yml`.

---

## Paso 3 · Controladores y REST

**Archivos:** todo `J/Controladores/` (10 controladores)

### 3.1 Conceptos REST
- **Recursos con nombre en plural:** `/api/v1/eventos`, `/api/v1/eventos/{id}/inscripciones`.
- **`/v1`** es el versionado: si cambia la API, se crea una `/v2` sin romper a los clientes antiguos.
- **Verbos:**
  - `GET`: leer.
  - `POST`: crear.
  - `PUT`: reemplazar entero (editar el evento).
  - `PATCH`: cambiar una parte (estado, asistencia, leída).
  - `DELETE`: borrar.

### 3.2 Anotaciones que salen en los controladores
| Anotación | Qué hace |
|---|---|
| `@RestController` | Controlador cuya respuesta se convierte en JSON |
| `@RequestMapping("/api/v1/...")` | Prefijo de todas las rutas de la clase |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping` | Verbo + ruta |
| `@PathVariable` | Valor que va en la ruta (`/eventos/{id}`) |
| `@RequestParam` | Parámetro `?mes=3&anio=2027` |
| `@RequestBody` | El JSON del cuerpo convertido en un DTO |
| `@Valid` | Valida el DTO antes de entrar al método (lo verás en el paso 4) |
| `@ParameterObject` + `Pageable` + `@PageableDefault` | Paginación `?page=0&size=10&sort=id` |
| `@AuthenticationPrincipal UsuarioPrincipal` | El usuario que viene en el token (paso 6) |
| `@PreAuthorize("hasRole('ADMIN')")` | Solo ese rol puede llamar al método (paso 6) |
| `@ResponseStatus(HttpStatus.NO_CONTENT)` | Fija el código de respuesta (204) |
| `@RequiredArgsConstructor` (Lombok) | Constructor para inyectar el servicio |

### 3.3 Patrones que tienes que saber explicar
- **201 con `Location`** (por ejemplo, `CursoController.crear`):
  `ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri()` → `ResponseEntity.created(location).body(dto)`.
- **200 o 201 según el caso** (`InscripcionController.inscribir`): el servicio devuelve `Resultado(inscripcion, creada)`. Si `creada` es `true`, responde 201; si actualizó una que ya existía, 200.
- **Subida de fotos:** `consumes = MULTIPART_FORM_DATA_VALUE`, con el campo `archivo`.
- **Descarga de fotos:** `GET /fotos/{id}` devuelve el fichero con su `Content-Type`.

### 3.4 Mapa de endpoints
| Controlador | Endpoints | Quién |
|---|---|---|
| `AuthController` | `POST /auth/registro`, `POST /auth/login` | Público |
| `EventoController` | `GET /categorias`, `GET /lugares`, `GET /eventos`, `GET /eventos/calendario`, `GET /eventos/{id}`, `POST /eventos`, `PUT /eventos/{id}`, `PATCH /eventos/{id}/estado` | Los GET son públicos; crear, editar y cambiar estado: ORGANIZADOR o ADMIN |
| `InscripcionController` | `POST /eventos/{id}/inscripciones`, `DELETE /eventos/{id}/inscripciones/me`, `GET /usuarios/me/eventos`, `GET /eventos/{id}/inscripciones`, `PATCH .../inscripciones/{iid}/asistencia` | ESTUDIANTE las tres primeras; ORGANIZADOR o ADMIN las dos últimas |
| `PublicacionController` | `POST /eventos/{id}/publicaciones`, `GET /eventos/{id}/publicaciones`, `POST /publicaciones/{id}/fotos`, `GET /fotos/{id}` | Los GET son públicos |
| `NotificacionController` | `GET /notificaciones`, `PATCH /notificaciones/{id}/leida` | Autenticado (solo las suyas) |
| `InformeController` | `GET /informes/participacion` | ADMIN |
| `CursoController` *(añadido)* | `GET /cursos`, `GET /cursos/{id}`, `POST`, `DELETE` | Los GET son públicos; el resto, ADMIN |
| `LugarController` *(añadido)* | `GET /lugares/{id}`, `POST`, `DELETE` | ORGANIZADOR o ADMIN; crear y borrar, ADMIN |
| `UsuarioController` *(añadido)* | `GET /usuarios/me`, `GET /usuarios`, `GET /usuarios/{id}`, `POST`, `DELETE` | `/me` para cualquier autenticado; el resto, ADMIN |
| `FotoController` *(añadido)* | `GET /eventos/{id}/fotos`, `DELETE /fotos/{id}` | GET público; borrar, el autor o un admin |

**Practica:** en Swagger, lanza un GET público de cada controlador sin token y apunta lo que sale.

**Preguntas**
7. ¿Diferencia entre PUT y PATCH? Pon un ejemplo del proyecto.
8. ¿Por qué el controlador no tiene ninguna regla de negocio?
9. ¿Qué es la cabecera `Location` y cuándo se envía?
10. ¿Cómo sabe el controlador qué usuario hace la petición?

**Respuestas**
7. PUT reemplaza el recurso entero (`PUT /eventos/{id}` con todos los campos). PATCH cambia una parte (`PATCH /eventos/{id}/estado` solo con el estado).
8. Para separar responsabilidades: el controlador solo se ocupa de HTTP, y la lógica se puede reutilizar (la tarea programada llama a los mismos servicios).
9. Una cabecera de la respuesta 201 con la URL del recurso creado, por ejemplo `/api/v1/cursos/7`.
10. Con `@AuthenticationPrincipal UsuarioPrincipal`, que el filtro JWT dejó en el `SecurityContext` (paso 6).

---

## Paso 4 · DTOs, validación y mapeador

**Archivos:** todo `J/DTO/` y `J/Validadores/`

### 4.1 DTOs
- Son **records** de Java: inmutables, con constructor, getters, `equals` y `toString` generados.
- **Entrada:** `EventoRequestDTO`, `InscripcionRequestDTO`, `UsuarioRequestDTO`, `LoginRequestDTO`, `EventoFiltroDTO` y `PeticionesDTO` (agrupa `CambioEstado`, `PasarLista`, `NuevaPublicacion`, `NuevoCurso`, `NuevoLugar`, `NuevoUsuario`).
- **Salida:** `EventoResponseDTO`, `InscripcionResponseDTO`, `UsuarioResponseDTO`, `AuthResponseDTO`, `CategoriaResponseDTO`, `ParticipacionDto` y `RespuestasDTO` (agrupa `Lugar`, `Curso`, `Publicacion`, `Foto`, `Calendario`, `Informe`…).
- **Por qué:** no se expone la contraseña ni la estructura interna, la API no cambia si cambian las entidades y cada petición pide solo lo que necesita.

### 4.2 Bean Validation
| Anotación | Ejemplo en el proyecto |
|---|---|
| `@NotBlank` | `titulo`, `email`, `password`, `texto` |
| `@NotNull` | `fechaInicio`, `lugarId`, `tipo`, `estado` |
| `@Size(max = …)` | `titulo` 150, `descripcion` 2.000, texto de publicación 2.000 |
| `@Size(min = 8, max = 72)` | `password` (72 es el máximo que admite BCrypt) |
| `@Email` | `email` |
| `@Positive` | `aforo` |

Si falla cualquiera, ni se entra en el método del controlador: responde **400** con la lista de campos erróneos.

### 4.3 Validador propio `@RangoFechasEvento` (parte de la RN-01)
- **La anotación** (`RangoFechasEvento.java`):
  - `@Target(ElementType.TYPE)`: se pone **en la clase**, porque compara dos campos entre sí.
  - `@Constraint(validatedBy = RangoFechasEventoValidator.class)`: dice qué clase hace la comprobación.
- **El validador** (`RangoFechasEventoValidator`) implementa `ConstraintValidator<RangoFechasEvento, EventoRequestDTO>`. Su `isValid()` comprueba:
  1. `fechaFin` posterior a `fechaInicio`.
  2. `fechaLimiteInscripcion` no posterior a `fechaInicio`.

  Con `addPropertyNode("fechaFin")` el error se asocia al campo concreto.

### 4.4 Mapeador (MapStruct)
- `@Mapper(componentModel = "spring")`: MapStruct genera en compilación una clase que implementa la interfaz y la registra como bean.
- Métodos como `aCursoDto(Curso)`: tú escribes solo la firma y MapStruct copia los campos con el mismo nombre.

**Practica:** `POST /auth/registro` con un email mal escrito y una contraseña de 3 letras → mira el 400 y los campos.

**Preguntas**
11. ¿Por qué `@RangoFechasEvento` va en la clase y no en un campo?
12. ¿Qué código HTTP da un DTO no válido?
13. ¿Qué ventaja tiene MapStruct frente a copiar los campos a mano?

**Respuestas**
11. Porque compara varios campos entre sí (fin con inicio, límite con inicio). Una anotación de campo solo ve su propio valor.
12. 400. Spring lanza `MethodArgumentNotValidException` y el `GlobalExceptionHandler` lo convierte en un error JSON (paso 5).
13. Menos código repetido y menos errores: lo genera al compilar.

---

## Paso 5 · Excepciones y códigos HTTP

**Archivos:** todo `J/Excepciones/`

### 5.1 Cómo funciona
- Hay excepciones propias: `RecursoNoEncontradoException`, `AccesoProhibidoException`, `ConflictoException`, `ReglaNegocioException` y `FicheroNoValidoException`.
- **Los servicios solo lanzan la excepción** (`throw new ReglaNegocioException("...")`).
- **`GlobalExceptionHandler`** (`@RestControllerAdvice`) la captura con `@ExceptionHandler` y la convierte en la respuesta.
- Todas salen en formato **ProblemDetail** (RFC 9457): `type`, `title`, `status`, `detail` e `instance`.

### 5.2 La tabla (apréndetela de memoria)
| Excepción | Código |
|---|---|
| Validación `@Valid` (`MethodArgumentNotValidException`) | 400 |
| Sin token, token malo o login incorrecto (`AuthenticationException`) | 401 |
| `AccesoProhibidoException`, `AccessDeniedException` | 403 |
| `RecursoNoEncontradoException` | 404 |
| `ConflictoException`, `DataIntegrityViolationException` | 409 |
| `FicheroNoValidoException`: demasiado grande | 413 |
| `FicheroNoValidoException`: tipo no permitido | 415 |
| `ReglaNegocioException` | 422 |

**Practica:** en Swagger, provoca un 404 (`GET /eventos/999`) y mira los campos del ProblemDetail.

**Preguntas**
14. ¿Por qué un único `@RestControllerAdvice` y no un `try/catch` en cada controlador?
15. ¿Qué es ProblemDetail?

**Respuestas**
14. Un solo sitio y el mismo formato para todos los errores. Los servicios solo lanzan y el código queda limpio.
15. Un formato estándar de error en JSON (`type`, `title`, `status`, `detail`, `instance`).

---

## Paso 6 · Seguridad

**Archivos:** todo `J/Seguridad/` (`SecurityConfig`, `JwtService`, `JwtAuthFilter`, `UsuarioPrincipal`, `SecurityErrorHandlers`)

### 6.1 El flujo completo
```
1. POST /auth/login  →  AuthService comprueba la contraseña (BCrypt)  →  JwtService.generar()  →  token
2. Petición con  Authorization: Bearer <token>
3. JwtAuthFilter  →  JwtService.validar()  →  UsuarioPrincipal en el SecurityContext
4. SecurityConfig: ¿ruta pública o autenticada?          → si falta el token: 401
5. @PreAuthorize en el controlador: ¿tienes el rol?      → si no: 403
6. Servicio: ¿es tuyo el recurso? (exigirGestor…)        → si no: 403
```

### 6.2 Cada clase
- **`JwtService`**:
  - **Genera** el token con `subject` = email, `claim uid` = id, `claim rol` = rol, y caducidad de 60 min.
  - Lo **firma** con HMAC usando `JWT_SECRET` (`Keys.hmacShaKeyFor`).
  - **Valida** la firma y la caducidad. Si alguien cambia el token, la firma no cuadra y se rechaza.
- **`JwtAuthFilter`** (`OncePerRequestFilter`):
  - Lee la cabecera `Authorization`. Si empieza por `Bearer ` y el token es válido, crea un `UsernamePasswordAuthenticationToken` con el `UsuarioPrincipal` y sus roles y lo guarda en el `SecurityContextHolder`.
  - Si el token no vale, **no hace nada** y la ruta protegida dará 401.
  - No es `@Component`: se crea dentro de `SecurityConfig`, para que solo se ejecute en la cadena de seguridad.
- **`SecurityConfig`**:
  - `@EnableWebSecurity` y `@EnableMethodSecurity` (esta segunda activa `@PreAuthorize`).
  - `csrf` desactivado: no hay cookies de sesión, así que no hay ataque CSRF posible.
  - `SessionCreationPolicy.STATELESS`: el servidor no guarda sesiones; cada petición lleva su token.
  - Rutas públicas: Swagger, `/api/v1/auth/**` y los GET de consulta (eventos, calendario, publicaciones, fotos, categorías, cursos). `anyRequest().authenticated()` para el resto.
  - `addFilterBefore(new JwtAuthFilter(...), UsernamePasswordAuthenticationFilter.class)`.
  - Bean `PasswordEncoder` = `BCryptPasswordEncoder`.
- **`UsuarioPrincipal`**: record con `id`, `email` y `rol`. `autoridades()` añade el prefijo `ROLE_`, porque `hasRole('ADMIN')` busca `ROLE_ADMIN`.
- **`SecurityErrorHandlers`**: los 401 y 403 que ocurren **en el filtro** (antes de llegar al controlador) también salen en formato ProblemDetail.

**Practica:**
- Haz login y pega el token en jwt.io: mira el `uid` y el `rol`.
- Sin token, `POST /eventos` → **401**.
- Como Hugo, `GET /informes/participacion` → **403**.

**Preguntas**
16. Diferencia entre 401 y 403.
17. ¿Qué es *stateless* y por qué permite desactivar CSRF?
18. ¿Qué pasa si alguien cambia `"rol":"ESTUDIANTE"` por `"ADMIN"` dentro del token?
19. ¿Por qué BCrypt y no guardar la contraseña tal cual?
20. ¿Por qué existe `SecurityErrorHandlers` si ya está `GlobalExceptionHandler`?

**Respuestas**
16. 401: no sé quién eres (sin token, token malo o caducado). 403: sé quién eres, pero no tienes permiso.
17. *Stateless*: el servidor no guarda sesión y cada petición lleva su token. CSRF ataca a las cookies de sesión del navegador; sin cookies no hay ataque.
18. La firma HMAC deja de coincidir, `JwtService.validar()` lo rechaza y la petición da 401.
19. Si roban la BD no se pueden leer las contraseñas. BCrypt añade sal (dos contraseñas iguales dan hashes distintos) y es lento a propósito, para frenar la fuerza bruta.
20. Porque los 401 y 403 del filtro ocurren **antes** de llegar al controlador, y ahí el `@RestControllerAdvice` no actúa.

---

## Paso 7 · `AuthService` y `EventoService` → RN-01, RN-02 y RN-06

**Archivos:** `J/service/AuthService.java`, `J/service/EventoService.java`

### 7.1 Conceptos de servicio (valen para todos los servicios)
- `@Service`: clase con la lógica de negocio.
- `@Transactional`: todo el método es una transacción. Si algo lanza una excepción, **se deshace todo**.
- `@Transactional(readOnly = true)` en las lecturas: más eficiente.
- Se inyecta `Clock` para saber la hora actual (paso 2).

### 7.2 `AuthService`
- `registrar()`:
  - siempre con rol **ESTUDIANTE** (nadie se registra como admin);
  - email o username repetido → **409**;
  - la contraseña se guarda con **BCrypt**.
- `login()`: busca el email y comprueba la contraseña con `passwordEncoder.matches()`. Si falla → `BadCredentialsException` → **401**. Si va bien, devuelve el token.

### 7.3 `EventoService`
| Método | Qué hace | Regla |
|---|---|---|
| `listar()` | Listado filtrado y paginado; cada rol ve unos eventos | RN-02 |
| `calendario()` | Eventos del mes, solo PUBLICADO y FINALIZADO | RN-02 |
| `detalle()` | Detalle con su historial de cambios. Un borrador ajeno da **404** | RN-02, RN-06 |
| `crear()` | Valida aforo y solape, y crea **siempre en BORRADOR** con el usuario como organizador | RN-01, RN-02 |
| `editar()` | Solo el gestor (403); solo BORRADOR o PUBLICADO (422); no bajar el aforo por debajo de las plazas ocupadas (422); historial y aviso si está publicado; si sube el aforo, entra gente de la lista de espera | RN-01, RN-05, RN-06 |
| `cambiarEstado()` | Comprueba la transición (422); no publicar algo ya terminado; al cancelar, avisa a los inscritos | RN-02, RN-06 |
| `finalizarEventosTerminados()` | PUBLICADO → FINALIZADO cuando ya ha acabado (lo llama la tarea programada) | RN-02 |
| `validarAforoYSolape()` | aforo > aforo del lugar → **422**; solape en el mismo lugar → **409** | RN-01 |
| `exigirGestor()` | Si no eres el organizador del evento ni admin → **403** | Propiedad |
| `registrar()` | Guarda en el historial el campo, el valor anterior, el nuevo, la fecha y el autor | RN-06 |

### 7.4 Transiciones de estado (RN-02)
```
BORRADOR ──► PUBLICADO ──► FINALIZADO (automático)
   │             │
   └──► CANCELADO ◄┘
```
Cualquier otra → **422**.

**Practica:**
- Clip 2 del guion: crear el torneo, solape, aforo, publicar dos veces y borrador sin token.
- Los pasos 1-3 del clip 4: mover el concierto y ver el historial.
- Como Lucía, edita el evento 9 (es de Marcos) → **403**.

**Preguntas**
21. ¿Por qué el registro siempre da rol ESTUDIANTE?
22. ¿Qué pasa con los cambios si a mitad de `editar()` se lanza una excepción?
23. ¿Por qué `editar()` guarda los valores antes de modificar nada?
24. ¿Por qué no basta `@PreAuthorize` para que Lucía no edite el evento de Marcos?
25. ¿Por qué un borrador ajeno devuelve 404 y no 403?

**Respuestas**
21. Para que nadie se dé permisos de organizador o admin. Esos usuarios los crea el admin con `POST /usuarios`.
22. `@Transactional` hace *rollback*: no se guarda ningún cambio a medias.
23. Para poder registrar en el historial el valor anterior y el nuevo de cada campo que cambia (RN-06).
24. `@PreAuthorize` solo mira el **rol** (los dos son ORGANIZADOR). Que el evento sea **suyo** se comprueba en el servicio con `exigirGestor()`.
25. Para no revelar que el evento existe. Un 403 diría «existe, pero no puedes verlo».

---

## Paso 8 · `InscripcionService` → RN-03, RN-04, RN-05, RN-07 y RN-08

**Archivo:** `J/service/InscripcionService.java`

### 8.1 `inscribir()`, paso a paso (el método más importante del proyecto)
1. Busca el evento **bloqueando su fila**, para que dos personas no cojan a la vez la última plaza.
2. Si es un borrador → **404**.
3. **RN-03:** si el evento tiene cursos y el tuyo no está → **403**.
4. **RN-04:** si no está PUBLICADO → **422**; si ya pasó la fecha límite (o el inicio, si no tiene límite) → **422**.
5. **RN-04:** si ya tienes inscripción, se **actualiza** (`creada = false` → 200). Si no, se crea (`creada = true` → 201).
6. **RN-05:** «asistiré» con plazas libres → `ACTIVA`; sin plazas → `EN_ESPERA`. «Me interesa» no ocupa plaza.
7. Si cambias de «asistiré» a «me interesa», liberas la plaza y entra el primero de la lista.

### 8.2 El resto de métodos
| Método | Qué hace | Regla |
|---|---|---|
| `borrarse()` | Borra tu inscripción; si tenías plaza, llama a `promoverListaEspera()` | RN-05 |
| `promoverListaEspera()` | Mientras queden plazas libres, pasa al primero en espera (por orden de llegada) a `ACTIVA` y le envía `PLAZA_OBTENIDA` | RN-05 |
| `agenda()` | Tus eventos (`/usuarios/me/eventos`) | Propiedad |
| `listarPorEvento()` | Inscritos de un evento, solo su organizador o un admin | RN-08 |
| `pasarLista()` | Gestor (403); solo inscripciones con plaza (422); solo eventos ya empezados | RN-08 |
| `enviarRecordatorios()` | Envía 24 h y 1 h antes, solo a quien tiene plaza; marca `recordatorio24h` / `recordatorio1h` para que no se repitan | RN-07 |
| `respuesta()` | Construye el DTO y calcula la `posicionEspera` | RN-05 |
| record `Resultado` | Lleva la inscripción y si se creó o se actualizó | RN-04 |

**Practica:**
- El clip 3 completo: Hugo 403 → 422 → 200; Ana se borra y entra Diego.
- El final del clip 4: los recordatorios de Iván.
- El principio del clip 5: Marcos pasa lista.

**Preguntas**
26. ¿En qué orden se comprueban las reglas en `inscribir()` y por qué importa?
27. ¿Qué pasaría sin el bloqueo si dos alumnos piden la última plaza a la vez?
28. ¿Por qué pedir «asistiré» cuando ya tenías «me interesa» devuelve 200 y no 201?
29. ¿Cómo se consigue que un recordatorio se envíe una sola vez?
30. ¿Por qué no se pasa lista a los que están en espera?

**Respuestas**
26. Curso → estado → plazo → inscripción existente → plazas. Primero va lo que te impide del todo la inscripción (403, 422), y solo al final se decide si hay plaza.
27. Las dos leerían que queda 1 plaza y las dos entrarían. Con el bloqueo, la segunda espera y ya ve el aforo lleno.
28. Porque no se crea nada nuevo: se actualiza la inscripción que ya había. 201 significa «creado».
29. Cada inscripción guarda `recordatorio24h` y `recordatorio1h`. Solo se envía si está a `false` y después se pone a `true`.
30. Porque quien estaba en espera no tenía plaza y no podía ir.

---

## Paso 9 · El resto de servicios → RN-09, RN-10 y lo añadido

**Archivos:** `J/service/PublicacionService.java`, `InformeService.java`, `NotificacionService.java`, `CatalogoService.java`, `UsuarioService.java`

### 9.1 `NotificacionService` (la usan todos los demás)
- `notificar()`: crea una notificación para un usuario.
- `notificarInscritos()`: avisa a todos los inscritos de un evento menos al autor del cambio (RN-06).
- `listar()`: solo las tuyas, con un filtro opcional `leida`.
- `marcarLeida()`: si la notificación es de otro → **403**.

### 9.2 `PublicacionService` → RN-09 y ficheros
- `crear()`:
  - solo eventos FINALIZADO (**422**);
  - solo el organizador, un admin o un asistente CONFIRMADO (**403**);
  - avisa a los inscritos con `NUEVOS_RESULTADOS`.
- `subirFoto()`:
  - solo el autor de la publicación (**403**);
  - máximo 10 fotos (`MAX_FOTOS`, **422**);
  - fichero vacío → **400**; más de 5 MB → **413**;
  - solo JPEG, PNG o WebP → **415**. Se mira el `Content-Type` **y** los primeros bytes del fichero (`firmaCorrecta()`), así no cuela un `.exe` renombrado a `.jpg`;
  - se guarda en disco con un nombre **UUID**, y en la BD solo los metadatos;
  - `orden` = el mayor que ya existe + 1 (lo arreglamos para que no se repita tras borrar una foto).
- `descargar()`: devuelve el fichero con su tipo, sin salir de la carpeta de subidas.
- `fotosDeEvento()` *(añadido)*: las fotos de un evento, si el evento es visible.
- `borrarFoto()` *(añadido)*: solo el autor o un admin (**403**). Borra la fila **y** el fichero del disco.

### 9.3 `InformeService` → RN-10
- `participacion(desde, hasta)`: si `hasta` es anterior a `desde` → **422**.
- Devuelve dos listas: `porCategoriaYCurso` y `porMes`.
- Solo cuenta asistencia **CONFIRMADA** en eventos **FINALIZADO**.

### 9.4 `CatalogoService` *(añadido)*
- Cursos: nombre único (**409**); no se borra un curso con alumnos o con eventos restringidos a él (**409**).
- Lugares: nombre único (**409**); no se borra un lugar con eventos (**409**).

### 9.5 `UsuarioService` *(añadido)*
- `crear()`:
  - el admin crea usuarios de cualquier rol;
  - email o username repetido → **409**;
  - un ESTUDIANTE sin curso → **422**, y el personal no lleva curso (**422**).
- `borrar()`:
  - no puedes borrarte a ti mismo (**422**);
  - no se borra a quien organiza eventos o tiene publicaciones o cambios (**409**);
  - si el alumno borrado tenía plaza, entra el primero de la lista de espera (RN-05).
- `yo()`: tu perfil (`/usuarios/me`).

**Practica:**
- El resto del clip 5: Ana publica, Hugo 403 y 400, y el informe.
- Sube una foto a la publicación de Ana con `POST /publicaciones/{id}/fotos` (campo `archivo`).
- Como admin, intenta borrar a Lucía (organiza eventos) → **409**.

**Preguntas**
31. ¿Por qué se comprueban los primeros bytes de la imagen y no solo la extensión?
32. ¿Por qué no se guarda la foto con su nombre original?
33. ¿Por qué el informe no cuenta los «asistiré»?
34. ¿Qué pasa con la lista de espera si el admin borra a un alumno con plaza?

**Respuestas**
31. Porque la extensión y el `Content-Type` se pueden falsificar. Los primeros bytes («firma mágica») dicen el tipo real.
32. Por seguridad: el nombre original puede chocar con otro, llevar caracteres raros o intentar salirse de la carpeta (`../../`). Un UUID es único y seguro.
33. Porque decir «asistiré» no significa ir. Solo cuenta lo confirmado al pasar lista en eventos finalizados.
34. `UsuarioService.borrar()` llama a `promoverListaEspera()` y entra el primero de la lista.

---

## Paso 10 · Tareas programadas, Swagger y repaso final

### 10.1 Tareas programadas (`J/Tareas/TareasProgramadas.java`)
- `@Component` con `@Scheduled(cron = "${app.scheduling.cron}", zone = "Europe/Madrid")`. Funciona gracias a `@EnableScheduling` en `AppConfig`.
- **Sin lógica propia:** llama a `inscripcionService.enviarRecordatorios()` (RN-07) y a `eventoService.finalizarEventosTerminados()` (RN-02).
- Envuelta en `try/catch` y con `log.info` / `log.error` (`@Slf4j`), para que un error no la detenga y quede registrado.
- **Idempotente:** da igual cuántas veces se ejecute, el resultado es el mismo.
- Cron `0 0/15 * * * *` = segundo 0, minuto 0, 15, 30 y 45, todas las horas y todos los días.

### 10.2 Swagger
- Lo genera **springdoc** leyendo los controladores. Está en `/swagger-ui.html` y el JSON en `/v3/api-docs`.
- El botón **Authorize** existe gracias al esquema `bearerAuth` de `AppConfig`.

### 10.3 Problemas que resolvimos (te pueden preguntar)
| Problema | Causa | Solución |
|---|---|---|
| `EndPosTable` al compilar | Lombok 1.18.42 con JDK 27 | Lombok 1.18.46 y el proyecto en JDK 21 |
| `Error starting ApplicationContext` | El usuario de la BD no existía y faltaba `DB_PASSWORD` | Crear el usuario y poner las variables de entorno |
| 500 en todo | Se borró el esquema con la app arrancada | Reiniciar la app |
| Faltaban controladores del original | — | Añadimos `CursoController`, `LugarController`, `UsuarioController` y `FotoController` |

### 10.4 Repaso final
1. Haz el guion del vídeo entero en Swagger (antes, el reset del apartado 0.3 del guion).
2. Contesta las 37 preguntas tapando las respuestas.
3. Repasa la lista de comprobación del final.

**Preguntas**
35. ¿Por qué la tarea programada no tiene lógica?
36. ¿Qué significa que la tarea sea idempotente?
37. Explica de principio a fin qué pasa cuando Hugo pide inscribirse al evento 3.

**Respuestas**
35. Para que la lógica esté en los servicios (reutilizable y fácil de probar). La tarea solo decide **cuándo** se ejecuta.
36. Que se puede ejecutar muchas veces con el mismo resultado: no repite recordatorios y solo finaliza los PUBLICADO que ya acabaron.
37. Hugo envía `POST /eventos/3/inscripciones` con su token:
    1. `JwtAuthFilter` valida el token y pone su `UsuarioPrincipal`.
    2. `@PreAuthorize` comprueba que es ESTUDIANTE.
    3. `@Valid` comprueba el DTO.
    4. `InscripcionService.inscribir()` bloquea el evento, ve que tiene el curso 2º Bach y Hugo es de 1º, y lanza `AccesoProhibidoException`.
    5. `GlobalExceptionHandler` la convierte en un ProblemDetail con **403**.

---

## Plan exprés (si solo tienes 3 días)
- **Día A:** pasos 1 a 5 (visión general, configuración, controladores, DTOs y excepciones).
- **Día B:** pasos 6 a 8 (seguridad, eventos e inscripciones), con el guion del vídeo en Swagger.
- **Día C:** pasos 9 y 10, y las 37 preguntas sin mirar.

## Lista de comprobación antes del examen
- [ ] Sé dibujar el camino de una petición por las capas.
- [ ] Sé qué hace cada dependencia del `pom.xml` y cada parte de `application.yml`.
- [ ] Sé qué hace cada anotación de los controladores.
- [ ] Me sé el endpoint, el rol y el código de respuesta de cada controlador.
- [ ] Sé cómo funciona `@RangoFechasEvento`.
- [ ] Me sé la tabla de excepciones y códigos HTTP.
- [ ] Sé dibujar el flujo del JWT de principio a fin.
- [ ] Sé explicar las 10 reglas: qué piden, en qué servicio están y qué código dan.
- [ ] Sé explicar `inscribir()` paso a paso.
- [ ] Sé qué hace la tarea programada y por qué es idempotente.
- [ ] Sé contar los problemas que resolvimos y cómo.
