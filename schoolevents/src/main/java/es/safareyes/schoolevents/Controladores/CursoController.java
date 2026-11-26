package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.service.CatalogoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/** Cursos: consulta pública (hace falta el id para registrarse) y mantenimiento solo para ADMIN. */
@RestController
@RequestMapping("/api/v1/cursos")
@RequiredArgsConstructor
public class CursoController {

    private final CatalogoService catalogoService;

    @GetMapping
    public List<RespuestasDTO.Curso> listar() {
        return catalogoService.cursos();
    }

    @GetMapping("/{id}")
    public RespuestasDTO.Curso obtener(@PathVariable Long id) {
        return catalogoService.curso(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<RespuestasDTO.Curso> crear(@Valid @RequestBody PeticionesDTO.NuevoCurso dto) {
        RespuestasDTO.Curso creado = catalogoService.crearCurso(dto);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        catalogoService.borrarCurso(id);
    }
}
