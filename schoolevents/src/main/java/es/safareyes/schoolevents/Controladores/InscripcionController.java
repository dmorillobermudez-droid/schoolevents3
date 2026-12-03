package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.*;
import es.safareyes.schoolevents.Provisional.UsuarioActual;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import es.safareyes.schoolevents.service.InscripcionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InscripcionController {

    private final InscripcionService inscripcionService;

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ESTUDIANTE')")
    @PostMapping("/eventos/{id}/inscripciones")
    public ResponseEntity<InscripcionResponseDTO> inscribir(@PathVariable Long id,
                                                            @Valid @RequestBody InscripcionRequestDTO dto,
                                                            @UsuarioActual UsuarioPrincipal usuario) {
        var r = inscripcionService.inscribir(id, dto, usuario);
        return ResponseEntity.status(r.creada() ? HttpStatus.CREATED : HttpStatus.OK).body(r.inscripcion());
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ESTUDIANTE')")
    @DeleteMapping("/eventos/{id}/inscripciones/me")
    public ResponseEntity<Void> borrarse(@PathVariable Long id, @UsuarioActual UsuarioPrincipal usuario) {
        inscripcionService.borrarse(id, usuario);
        return ResponseEntity.noContent().build();
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ESTUDIANTE')")
    @GetMapping("/usuarios/me/eventos")
    public List<InscripcionResponseDTO> agenda(@UsuarioActual UsuarioPrincipal usuario) {
        return inscripcionService.agenda(usuario);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    @GetMapping("/eventos/{id}/inscripciones")
    public Page<InscripcionResponseDTO> listar(@PathVariable Long id,
                                               @ParameterObject @PageableDefault(size = 20, sort = "fechaSolicitud") Pageable pageable,
                                               @UsuarioActual UsuarioPrincipal usuario) {
        return inscripcionService.listarPorEvento(id, pageable, usuario);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    @PatchMapping("/eventos/{id}/inscripciones/{inscripcionId}/asistencia")
    public InscripcionResponseDTO pasarLista(@PathVariable Long id, @PathVariable Long inscripcionId,
                                             @Valid @RequestBody PeticionesDTO.PasarLista dto,
                                             @UsuarioActual UsuarioPrincipal usuario) {
        return inscripcionService.pasarLista(id, inscripcionId, dto.asistencia(), usuario);
    }
}
