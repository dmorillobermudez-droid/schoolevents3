# Ejercicio: crea tu propio controlador desde cero

Vas a crear **`CategoriaController`**: el mantenimiento de las categorías de los eventos (Ciencia, Deporte, Cultura…). Ahora mismo solo se pueden **listar**; tú vas a añadir ver una, crearla y borrarla.

Lo haces **tú solo**, paso a paso. Cada paso tiene:
- **Qué hacer:** lo que tienes que escribir.
- **Pistas:** para cuando te atasques.
- **Solución:** está oculta. Ábrela solo después de intentarlo.

> Antes de empezar: si usas git, crea una rama (`git checkout -b practica-categorias`) para poder deshacerlo todo al acabar. Si no, apunta los archivos que tocas.

---

## Paso 1 · Diseña en papel

**Qué hacer:** antes de tocar el código, rellena esta tabla en un papel. Piensa en el verbo, la ruta, quién puede hacerlo y qué código devuelve.

| Qué quiero | Verbo | Ruta | Quién puede | Responde |
|---|---|---|---|---|
| Ver una categoría | ? | ? | ? | ? |
| Crear una categoría | ? | ? | ? | ? |
| Borrar una categoría | ? | ? | ? | ? |

**Reglas de negocio que tiene que cumplir:**
- El nombre no puede repetirse.
- El color tiene que ser un hexadecimal como `#22C55E`.
- No se puede borrar una categoría que usa algún evento (se quedaría sin categoría).

**Pistas**
- Mira cómo está hecho `CursoController`: es casi igual.
- ¿Qué código se usa para «choca con algo que ya existe»?

::: solucion
| Qué quiero | Verbo | Ruta | Quién puede | Responde |
|---|---|---|---|---|
| Ver una categoría | GET | `/api/v1/categorias/{id}` | Cualquiera | 200, o 404 si no existe |
| Crear una categoría | POST | `/api/v1/categorias` | Solo ADMIN | 201; 409 si el nombre está repetido; 400 si los datos están mal |
| Borrar una categoría | DELETE | `/api/v1/categorias/{id}` | Solo ADMIN | 204; 409 si la usa algún evento |

**¿Y listar?** `GET /api/v1/categorias` **ya existe** en `EventoController`. Si lo vuelves a poner en tu controlador, la app **no arranca** («Ambiguous mapping»: dos métodos con el mismo verbo y la misma ruta). Por eso no lo hacemos.
:::

---

## Paso 2 · Prepara los repositorios (te lo doy hecho)

Los repositorios no entran en tu examen, así que aquí tienes lo que necesitas. Solo copia y pega.

En `Repositorios/CategoriaRepository.java`, dentro de la interfaz:
```java
boolean existsByNombreIgnoreCase(String nombre);
```

En `Repositorios/EventoRepository.java`, junto a `existsByLugarId`:
```java
boolean existsByCategoriaId(Long categoriaId);
```

Con solo escribir el nombre del método, Spring crea la consulta: *¿existe alguna categoría con este nombre?* y *¿existe algún evento con esta categoría?*

---

## Paso 3 · El DTO de entrada

**Qué hacer:** en `DTO/PeticionesDTO.java` añade un record **`NuevaCategoria`** con tres campos: `nombre`, `icono` y `color`. Ponle las validaciones:
- `nombre`: obligatorio, como mucho 100 caracteres.
- `icono`: obligatorio, como mucho 50 caracteres.
- `color`: obligatorio y con formato `#RRGGBB`.

El DTO de **salida** ya existe: `CategoriaResponseDTO(id, nombre, icono, color)`. El mapeador también: `mapeador.aCategoria(categoria)`.

**Pistas**
- Mira `NuevoCurso` en el mismo archivo.
- Para el color usa `@Pattern(regexp = "...")`. La expresión es: empieza por `#` y luego 6 caracteres de `0-9`, `A-F` o `a-f`.

::: solucion
```java
public record NuevaCategoria(@NotBlank @Size(max = 100) String nombre,
                             @NotBlank @Size(max = 50) String icono,
                             @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$",
                                     message = "El color debe tener el formato #RRGGBB") String color) {}
```
Como el archivo importa `jakarta.validation.constraints.*`, `@Pattern` ya está importado.
:::

---

## Paso 4 · El servicio: crea la clase

**Qué hacer:** clic derecho en la carpeta `service` → **New → Java Class** → **`CategoriaService`**. Ponle las anotaciones de un servicio e inyecta lo que vas a necesitar:
- el repositorio de categorías;
- el repositorio de eventos (para saber si una categoría está en uso);
- el mapeador.

**Pistas**
- Son las mismas tres anotaciones de clase que `CatalogoService`, aunque el log (`@Slf4j`) es opcional.
- Los campos, `private final`.

::: solucion
```java
package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.CategoriaResponseDTO;
import es.safareyes.schoolevents.DTO.Mapeador;
import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.Excepciones.ConflictoException;
import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Modelos.Categoria;
import es.safareyes.schoolevents.Repositorios.CategoriaRepository;
import es.safareyes.schoolevents.Repositorios.EventoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final Mapeador mapeador;

}
```
:::

---

## Paso 5 · El servicio: los tres métodos

**Qué hacer:** dentro de `CategoriaService` escribe:
1. **`obtener(Long id)`**: devuelve un `CategoriaResponseDTO`. Si no existe → `RecursoNoEncontradoException` (404).
2. **`crear(PeticionesDTO.NuevaCategoria dto)`**: si el nombre ya existe → `ConflictoException` (409). Si no, crea la `Categoria`, rellénala, guárdala y devuélvela como DTO.
3. **`borrar(Long id)`**: si no existe → 404. Si algún evento la usa → 409. Si no, bórrala.

**Pistas**
- Lectura: `@Transactional(readOnly = true)`. Escritura: `@Transactional`.
- `categoriaRepository.findById(id)` devuelve un `Optional`: usa `.orElseThrow(() -> new ...)`.
- `Categoria` tiene setters (`setNombre`, `setIcono`, `setColor`) gracias a Lombok.
- Guardar: `categoriaRepository.save(c)`. Borrar: `categoriaRepository.delete(c)`.
- Usa `.trim()` en el nombre para quitar espacios de los lados.
- Haz un método `private Categoria buscar(Long id)` para no repetir el `findById` dos veces.

::: solucion
```java
    @Transactional(readOnly = true)
    public CategoriaResponseDTO obtener(Long id) {
        return mapeador.aCategoria(buscar(id));
    }

    @Transactional
    public CategoriaResponseDTO crear(PeticionesDTO.NuevaCategoria dto) {
        String nombre = dto.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe la categoría «" + nombre + "»");
        }
        Categoria c = new Categoria();
        c.setNombre(nombre);
        c.setIcono(dto.icono().trim());
        c.setColor(dto.color().toUpperCase());
        return mapeador.aCategoria(categoriaRepository.save(c));
    }

    @Transactional
    public void borrar(Long id) {
        Categoria c = buscar(id);
        if (eventoRepository.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede borrar «" + c.getNombre() + "»: hay eventos con esta categoría");
        }
        categoriaRepository.delete(c);
    }

    private Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + id));
    }
```
**Fíjate:** el servicio no sabe nada de HTTP. Solo lanza excepciones; el `GlobalExceptionHandler` las convierte en 404 y 409.
:::

---

## Paso 6 · El controlador: crea la clase

**Qué hacer:** clic derecho en `Controladores` → **New → Java Class** → **`CategoriaController`**.
- Ponle las tres anotaciones de clase.
- La ruta base es `/api/v1/categorias`.
- Inyecta el servicio.

**Pistas**
- Una anotación para «atiendo peticiones y respondo JSON», otra para la ruta base y otra (de Lombok) para el constructor.
- **Alt + Enter** sobre lo que salga en rojo para importarlo.

::: solucion
```java
package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.CategoriaResponseDTO;
import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.service.CategoriaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

}
```
:::

---

## Paso 7 · El controlador: ver una categoría

**Qué hacer:** escribe el método **`obtener`** para `GET /api/v1/categorias/{id}`.

**Pistas**
- El `id` va **en la ruta**: ¿qué anotación lo coge?
- Si todo va bien es un 200 normal: no necesitas `ResponseEntity`.

::: solucion
```java
    @GetMapping("/{id}")
    public CategoriaResponseDTO obtener(@PathVariable Long id) {
        return categoriaService.obtener(id);
    }
```
:::

**🧪 Pruébalo ya.** Arranca la app → Swagger → `GET /api/v1/categorias/{id}` con `id` = **3** → debería salir *Deporte*… ¡pero sale **401**! Sigue al paso 8.

---

## Paso 8 · La seguridad: hacer público el GET

**Qué hacer:** que cualquiera pueda ver una categoría sin token.

**Pistas**
- ¿Por qué da 401? Porque en `SecurityConfig` todo lo que no está en la lista de públicas pide token (`anyRequest().authenticated()`).
- Busca la línea de `requestMatchers(HttpMethod.GET, ...)` y fíjate en cómo está `"/api/v1/cursos/*"`.

::: solucion
En `Seguridad/SecurityConfig.java`, añade `"/api/v1/categorias/*"` a la lista de GET públicos:
```java
.requestMatchers(HttpMethod.GET, "/api/v1/eventos", "/api/v1/eventos/calendario",
        "/api/v1/eventos/*", "/api/v1/eventos/*/publicaciones",
        "/api/v1/eventos/*/fotos", "/api/v1/categorias", "/api/v1/categorias/*",
        "/api/v1/cursos", "/api/v1/cursos/*", "/api/v1/fotos/*").permitAll()
```
Reinicia la app y repite la prueba: ahora **200** con *Deporte*. Con `id` = **999** → **404**.
:::

---

## Paso 9 · El controlador: crear

**Qué hacer:** escribe el método **`crear`** para `POST /api/v1/categorias`:
- solo ADMIN;
- recibe un `NuevaCategoria` en JSON y lo valida;
- responde **201** con la categoría creada y la cabecera `Location`.

**Pistas**
- Tres anotaciones en los parámetros/método: una de seguridad, una del verbo y dos en el parámetro (convertir el JSON y validarlo).
- Para el 201 con `Location`, copia la idea de `CursoController.crear`.
- Versión fácil si te lías: `return ResponseEntity.status(HttpStatus.CREATED).body(...)`.

::: solucion
```java
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CategoriaResponseDTO> crear(@Valid @RequestBody PeticionesDTO.NuevaCategoria dto) {
        CategoriaResponseDTO creada = categoriaService.crear(dto);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(location).body(creada);
    }
```
:::

---

## Paso 10 · El controlador: borrar

**Qué hacer:** escribe el método **`borrar`** para `DELETE /api/v1/categorias/{id}`: solo ADMIN y responde **204**.

**Pistas**
- Al borrar no se devuelve nada: ¿qué tipo de retorno pones?
- ¿Qué anotación cambia el 200 por un 204?

::: solucion
```java
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        categoriaService.borrar(id);
    }
```
:::

---

## Paso 11 · Prueba todo en Swagger

Reinicia la app y comprueba cada fila. Si algo no sale como dice la tabla, mira «Si algo falla» más abajo.

| # | Usuario | Petición | Debe salir |
|---|---|---|---|
| 1 | Sin token | `GET /categorias/3` | 200 (Deporte) |
| 2 | Sin token | `GET /categorias/999` | 404 |
| 3 | Sin token | `POST /categorias` | 401 |
| 4 | Hugo | `POST /categorias` | 403 |
| 5 | Admin | `POST` con el JSON de abajo | 201 (apunta el `id`, será el 7) |
| 6 | Admin | El mismo `POST` otra vez | 409 |
| 7 | Admin | `POST` con `"color": "verde"` | 400 |
| 8 | Admin | `POST` con `"nombre": ""` | 400 |
| 9 | Admin | `DELETE /categorias/1` (la usa la Feria de Ciencias) | 409 |
| 10 | Admin | `DELETE /categorias/7` (la tuya) | 204 |
| 11 | Sin token | `GET /categorias/7` | 404 (ya no existe) |

JSON para crear:
```json
{"nombre":"Tecnología","icono":"cpu","color":"#0EA5E9"}
```

Logins:
```json
{"email":"admin@schoolevents.es","password":"Admin1234!"}
```
```json
{"email":"hugo@alumnos.es","password":"Estudiante1234!"}
```

---

## Si algo falla

| Síntoma | Causa probable |
|---|---|
| La app no arranca: *Ambiguous mapping* | Has puesto un `@GetMapping` sin ruta (listar) y ya existe en `EventoController` |
| La app no arranca: *No property 'categoria' found* | Has escrito mal el nombre del método del repositorio (`existsByCategoriaId`) |
| Tu endpoint no sale en Swagger | Falta `@RestController`, o la clase no está dentro de `es.safareyes.schoolevents` |
| `NullPointerException` en el servicio | El campo no es `final`, o falta `@RequiredArgsConstructor` |
| Al crear llegan todos los campos `null` | Falta `@RequestBody` |
| Acepta un color `"verde"` | Falta `@Valid` en el controlador o `@Pattern` en el DTO |
| 401 en el GET | No lo has añadido a las rutas públicas de `SecurityConfig` |
| Cualquiera puede crear | Falta `@PreAuthorize("hasRole('ADMIN')")` |
| 200 en vez de 201 o 204 | Falta `ResponseEntity.created(...)` o `@ResponseStatus(NO_CONTENT)` |

---

## Cuando acabes

1. **Explícalo en voz alta** como en el examen: *«Para crear un controlador primero diseño la tabla de endpoints, luego el DTO, luego el servicio con las reglas, luego el controlador y por último la seguridad…»*.
2. **Repite el ejercicio otro día sin mirar las soluciones.**
3. **Deshazlo** si no quieres dejarlo en el proyecto: `git checkout .` y `git checkout main` si usaste una rama; si no, borra `CategoriaController` y `CategoriaService` y quita las líneas que añadiste.
4. **Reto extra:** añade `PUT /api/v1/categorias/{id}` para cambiar una categoría (solo ADMIN; 409 si el nuevo nombre ya lo tiene **otra** categoría).
