# Guía: volver a montar la seguridad paso a paso

En la rama `sin-seguridad` se ha quitado **toda la capa de seguridad** del proyecto: Spring Security, JWT, BCrypt,
`@PreAuthorize` y los errores 401/403. La aplicación sigue funcionando para que puedas probarla, pero
**cualquiera puede hacer cualquier cosa**. El objetivo de esta guía es que la vuelvas a escribir tú, entendiendo cada pieza.

Cada sitio de donde se quitó algo tiene un comentario `TODO SEGURIDAD (paso N)`. Para encontrarlos todos:

```bash
grep -rn "TODO SEGURIDAD" .
```

Si te atascas, la solución original está en la rama `master`, por ejemplo:

```bash
git show master:schoolevents/src/main/java/es/safareyes/schoolevents/Seguridad/SecurityConfig.java
```

Intenta escribir cada paso **antes** de mirar la solución.

---

## Paso 0 — Entender cómo funciona ahora (y por qué es peligroso)

Sin seguridad, el servidor necesita saber igualmente **quién** hace la petición: quién se inscribe, de quién son las
notificaciones, etc. Para eso se ha puesto un parche en el paquete `Provisional`:

- `@UsuarioActual` sustituye a `@AuthenticationPrincipal` en los controladores.
- `UsuarioActualResolver` lee la cabecera `X-Usuario-Id`, busca ese usuario en la base de datos y se lo pasa al controlador.
- `/auth/login` comprueba la contraseña (en claro) y devuelve el usuario. Su `id` es lo que pones en `X-Usuario-Id`.

**Pruébalo** (Swagger ya muestra la cabecera `X-Usuario-Id` en cada operación):

| Id | Rol |
|---|---|
| 1 | ADMIN |
| 2, 3 | ORGANIZADOR |
| 4 – 14 | ESTUDIANTE |

1. `GET /api/v1/usuarios` con `X-Usuario-Id: 4` (un estudiante) → devuelve **todos** los usuarios. Antes daba 403.
2. `GET /api/v1/usuarios/me` con `X-Usuario-Id: 1` → eres el administrador **sin saber su contraseña**.
3. Mira la tabla `usuarios` en la base de datos: las contraseñas están **en claro**.

Esos tres agujeros son lo que vas a cerrar:

| Problema | Solución | Paso |
|---|---|---|
| Las contraseñas se ven en la BD | BCrypt | 2 |
| Cualquiera dice "soy el usuario 1" | Token JWT firmado por el servidor | 3, 4, 5 |
| Un estudiante puede hacer cosas de admin | Roles con `@PreAuthorize` | 6 |
| Los errores de seguridad tienen otro formato | Manejadores 401/403 | 7 |

> **Lo que NO se ha quitado:** las comprobaciones de *propiedad* dentro de los servicios (`exigirGestor`, `esAdmin()`,
> "solo marcas tus notificaciones"…). Son reglas de negocio que usan la identidad, y siguen funcionando con el usuario
> que llega por la cabecera. El fallo está en que esa identidad no está verificada.

**Antes de empezar:** como `data.sql` ahora guarda las contraseñas en claro y usa `ON CONFLICT DO NOTHING`, si tu base
de datos ya tenía los usuarios con BCrypt el login fallará. Borra el volumen y vuelve a levantarla:

```bash
docker compose down -v
```

```bash
docker compose up -d
```

---

## Paso 1 — Añadir Spring Security

**Concepto.** Spring Security es una **cadena de filtros** que se ejecuta *antes* de llegar a tus controladores. Cada
petición pasa por ella. Un filtro puede dejarla pasar, rechazarla (401/403) o apuntar quién es el usuario.

**Qué hacer** en `pom.xml` (busca `TODO SEGURIDAD (paso 1)`):

```xml
<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
<dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-test</artifactId><scope>test</scope></dependency>
```

**Comprueba.** Arranca la app. Ahora **todo** devuelve 401, incluso `GET /api/v1/eventos`, y en la consola aparece
`Using generated security password: ...`. Es la configuración por defecto de Spring: cerrarlo todo. En el paso 3
decidirás tú qué se abre.

---

## Paso 2 — Contraseñas con BCrypt

**Concepto.** Una contraseña nunca se guarda en claro. Se guarda un **hash**: una transformación que no se puede
deshacer. BCrypt además:
- añade una **sal** aleatoria, así que dos usuarios con la misma contraseña tienen hashes distintos;
- es **lento a propósito**, para que probar millones de contraseñas cueste mucho.

Para comprobar el login no se "descifra" nada: se calcula el hash de lo que escribe el usuario y se compara con
`passwordEncoder.matches(enClaro, hashGuardado)`.

**Qué hacer:**
1. Crea un bean `PasswordEncoder` que devuelva `new BCryptPasswordEncoder()`. Puede ir en `SecurityConfig` (paso 3) o en `AppConfig`.
2. `AuthService.registrar` y `UsuarioService.crear`: inyecta el `PasswordEncoder` y guarda `passwordEncoder.encode(dto.password())`.
3. `AuthService.login`: cambia el `equals` por `passwordEncoder.matches(dto.password(), x.getPassword())`.
4. `data.sql`: vuelve a poner `crypt('Admin1234!', gen_salt('bf',10))` en cada usuario (lo hace PostgreSQL con `pgcrypto`, que ya está activado en `schema.sql`).
5. Borra el volumen de la BD otra vez (`docker compose down -v`).

**Pregunta para pensar:** ¿por qué la validación limita la contraseña a 72 caracteres? (Pista: es un límite de BCrypt.)

**Comprueba.** En la tabla `usuarios` las contraseñas empiezan por `$2a$10$...`. El `10` es el "coste".

---

## Paso 3 — `SecurityConfig`: qué rutas son públicas

**Concepto.** Una API REST con JWT es **sin estado** (*stateless*): el servidor no guarda sesiones. Cada petición trae
su token. Por eso:
- `SessionCreationPolicy.STATELESS`: no se crea sesión ni cookie `JSESSIONID`.
- `csrf` desactivado: el ataque CSRF aprovecha cookies que el navegador manda solo. Con un token en la cabecera `Authorization` no hay cookie que aprovechar.

**Qué hacer.** Crea `Seguridad/SecurityConfig.java`:

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/api/v1/auth/**").permitAll()
                // TÚ: añade los GET públicos (eventos, calendario, detalle, publicaciones, fotos, categorías, cursos…)
                .anyRequest().authenticated());
        return http.build();
    }
}
```

Para saber qué GET eran públicos, mira qué parámetros tienen `@UsuarioActual(obligatorio = false)` en los controladores,
más `/categorias`, `/cursos`, `/cursos/{id}`, `/fotos/{id}` y `/eventos/calendario`.

**Comprueba.** `GET /api/v1/eventos` vuelve a funcionar y `GET /api/v1/usuarios/me` da 401. Todavía no puedes entrar,
porque nadie te da un token. Eso es el paso 4.

---

## Paso 4 — Generar el token JWT en el login

**Concepto.** Un JWT son tres partes en Base64 separadas por puntos: `cabecera.datos.firma`.
- Los **datos** (*claims*) **se pueden leer**: no metas nada secreto. Aquí van el email, el id y el rol.
- La **firma** se calcula con una clave que solo conoce el servidor (`JWT_SECRET`). Si alguien cambia `"rol":"ESTUDIANTE"`
  por `"ADMIN"`, la firma deja de cuadrar y el token se rechaza. **Esto es lo que arregla el agujero de `X-Usuario-Id`.**
- Lleva **caducidad** (`exp`): si te roban un token, solo sirve durante un tiempo.

**Qué hacer:**
1. `pom.xml`: la propiedad `jjwt.version` (0.12.6) y las dependencias `jjwt-api`, `jjwt-impl` (runtime) y `jjwt-jackson` (runtime).
2. `application.yml`: `app.jwt.secret: ${JWT_SECRET}` y `app.jwt.expiration-minutes: 60`. En `.env` (y `.env.example`): `JWT_SECRET` con **al menos 32 caracteres**.
3. Crea `Seguridad/JwtService.java` con:
   - el constructor: lee el secreto con `@Value` y crea la clave con `Keys.hmacShaKeyFor(secreto.getBytes(UTF_8))`. Lanza una excepción si tiene menos de 32 bytes;
   - `String generar(UsuarioPrincipal p)`: `Jwts.builder().subject(email).claim("uid", id).claim("rol", rol).issuedAt(...).expiration(...).signWith(clave).compact()`;
   - `Optional<UsuarioPrincipal> validar(String token)`: `Jwts.parser().verifyWith(clave).build().parseSignedClaims(token)`. Si lanza una excepción, devuelve `Optional.empty()`.
4. Vuelve a crear `DTO/AuthResponseDTO` como `record AuthResponseDTO(String token, String tipo, long expiraEnSegundos, UsuarioResponseDTO usuario)`.
5. `AuthService.login` devuelve `AuthResponseDTO` con el token, y `AuthController.login` también.

**Comprueba.** Haz login y pega el token en <https://jwt.io>. Verás tus datos en claro. Cambia una letra del token y
comprueba con un test que `validar` devuelve vacío.

---

## Paso 5 — Leer el token en cada petición (el filtro)

**Concepto.** El login da el token; ahora hay que **leerlo en cada petición**. Eso lo hace un filtro propio que va
dentro de la cadena del paso 1:
1. Lee la cabecera `Authorization: Bearer <token>`.
2. Si el token es válido, guarda la identidad en el `SecurityContextHolder`.
3. Si no lo es, no hace nada: la petición sigue sin usuario y, si la ruta no es pública, Spring responde 401.

**Qué hacer:**
1. `UsuarioPrincipal`: añade `autoridades()`, que devuelve `List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()))`.
2. Crea `Seguridad/JwtAuthFilter extends OncePerRequestFilter`. En `doFilterInternal` crea un
   `UsernamePasswordAuthenticationToken(principal, null, principal.autoridades())`, guárdalo en el contexto y llama siempre a `chain.doFilter(...)`.
3. En `SecurityConfig`: `.addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class)`.
   No lo anotes con `@Component`: Spring Boot lo registraría también como filtro normal y se ejecutaría dos veces.
4. En **todos** los controladores, cambia `@UsuarioActual` y `@UsuarioActual(obligatorio = false)` por `@AuthenticationPrincipal`
   (import `org.springframework.security.core.annotation.AuthenticationPrincipal`). En las rutas públicas sin token llega `null`, igual que antes.
5. **Borra el paquete `Provisional`**, y en `AppConfig` el bloque `static { ... }` y el bean `cabeceraUsuario()`.

**Comprueba.** `X-Usuario-Id` ya no sirve para nada. `GET /usuarios/me` con `Authorization: Bearer <token>` te devuelve
**tu** usuario, y sin token da 401.

---

## Paso 6 — Roles con `@PreAuthorize`

**Concepto.** Hay dos preguntas distintas:
- **Autenticación** (401): ¿quién eres? Lo resuelven los pasos 4 y 5.
- **Autorización** (403): sé quién eres, pero ¿tienes permiso? Es este paso.

`hasRole('ADMIN')` busca la autoridad `ROLE_ADMIN`. Por eso `autoridades()` añade el prefijo `ROLE_`.

**Qué hacer:**
1. Añade `@EnableMethodSecurity` a `SecurityConfig`.
2. En los controladores, cada `// TODO SEGURIDAD (paso 6): @PreAuthorize(...)` ya dice qué roles hacen falta: quita el
   comentario y deja la anotación (import `org.springframework.security.access.prepost.PreAuthorize`).

**Comprueba.** Repite la prueba del paso 0: `GET /api/v1/usuarios` con el token de un estudiante da **403**, y con el del admin, 200.

---

## Paso 7 — Errores 401 y 403 con el mismo formato que el resto

**Concepto.** El 401 de una ruta sin token se produce **en el filtro**, antes de llegar al controlador, así que
`@RestControllerAdvice` (el `GlobalExceptionHandler`) no se entera. Spring Security tiene sus propios ganchos:
- `AuthenticationEntryPoint` → 401 (no autenticado);
- `AccessDeniedHandler` → 403 (sin permiso).

**Qué hacer:**
1. Crea `Seguridad/SecurityErrorHandlers` (`@Component`) que implemente las dos interfaces y escriba un `ProblemDetail`
   con `GlobalExceptionHandler.construir(...)` y un `ObjectMapper`.
2. En `SecurityConfig`: `.exceptionHandling(e -> e.authenticationEntryPoint(errores).accessDeniedHandler(errores))`.
3. `GlobalExceptionHandler`: añade manejadores para `AccessDeniedException` (403, lo lanza `@PreAuthorize`) y
   `AuthenticationException` (401).
4. Opcional: en `AuthService.login`, cambia `CredencialesIncorrectasException` por `BadCredentialsException` de Spring y
   borra la excepción propia.

**Comprueba.** Sin token, con un token falso o con un rol sin permiso, la respuesta tiene `title`, `status`, `detail`,
`instance` y `timestamp`, igual que un 404.

---

## Paso 8 — Swagger, pruebas y Postman

1. `AppConfig.openAPI()`: añade el esquema `bearerAuth` (`SecurityScheme` de tipo HTTP, `scheme("bearer")`,
   `bearerFormat("JWT")`) y `addSecurityItem(...)`. Aparece el botón **Authorize** en Swagger.
2. Vuelve a escribir `src/test/.../PruebasUnitariasTest.java` con dos tests de `JwtService`: un token válido devuelve la
   identidad, y un token manipulado (`token + "x"`) se rechaza.
3. La colección de Postman (`postman/`) ya usa tokens, así que vuelve a funcionar tal cual.

```bash
./mvnw test
```

---

## Resumen: cómo viaja una petición al final

```
Cliente ──Authorization: Bearer eyJ...──▶ JwtAuthFilter ──▶ ¿ruta pública? ──no──▶ ¿hay usuario? ──no──▶ 401 (SecurityErrorHandlers)
                                          (valida firma            │                      │ sí
                                           y caducidad)            │ sí                   ▼
                                                                   ▼               @PreAuthorize ──rol no vale──▶ 403
                                                              Controlador ◀──────────────┘ rol válido
                                                    (@AuthenticationPrincipal UsuarioPrincipal)
```
