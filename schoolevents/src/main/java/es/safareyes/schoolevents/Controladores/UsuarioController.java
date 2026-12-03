package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.DTO.UsuarioResponseDTO;
import es.safareyes.schoolevents.Provisional.UsuarioActual;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import es.safareyes.schoolevents.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Gestión de usuarios (ADMIN) y perfil propio. La agenda (/usuarios/me/eventos) está en InscripcionController. */
@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/me")
    public UsuarioResponseDTO yo(@UsuarioActual UsuarioPrincipal usuario) {
        return usuarioService.yo(usuario);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public Page<UsuarioResponseDTO> listar(@ParameterObject @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return usuarioService.listar(pageable);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public UsuarioResponseDTO obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> crear(@Valid @RequestBody PeticionesDTO.NuevoUsuario dto) {
        UsuarioResponseDTO creado = usuarioService.crear(dto);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(location).body(creado);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id, @UsuarioActual UsuarioPrincipal usuario) {
        usuarioService.borrar(id, usuario);
    }
}
