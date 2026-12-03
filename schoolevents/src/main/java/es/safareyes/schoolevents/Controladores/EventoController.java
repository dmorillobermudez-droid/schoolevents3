package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.*;
import es.safareyes.schoolevents.Provisional.UsuarioActual;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import es.safareyes.schoolevents.service.EventoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EventoController {

    private final EventoService eventoService;

    @GetMapping("/categorias")
    public List<CategoriaResponseDTO> categorias() {
        return eventoService.categorias();
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    @GetMapping("/lugares")
    public List<RespuestasDTO.Lugar> lugares() {
        return eventoService.lugares();
    }

    @GetMapping("/eventos")
    public Page<EventoResponseDTO> listar(@ParameterObject EventoFiltroDTO filtro,
                                          @ParameterObject @PageableDefault(size = 10, sort = "fechaInicio", direction = Sort.Direction.ASC) Pageable pageable,
                                          @UsuarioActual(obligatorio = false) UsuarioPrincipal usuario) {
        return eventoService.listar(filtro, pageable, usuario);
    }

    @GetMapping("/eventos/calendario")
    public RespuestasDTO.Calendario calendario(@RequestParam int mes,
                                               @RequestParam int anio) {
        return eventoService.calendario(mes, anio);
    }

    @GetMapping("/eventos/{id}")
    public EventoResponseDTO detalle(@PathVariable Long id, @UsuarioActual(obligatorio = false) UsuarioPrincipal usuario) {
        return eventoService.detalle(id, usuario);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    @PostMapping("/eventos")
    public ResponseEntity<EventoResponseDTO> crear(@Valid @RequestBody EventoRequestDTO dto,
                                                   @UsuarioActual UsuarioPrincipal usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventoService.crear(dto, usuario));
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    @PutMapping("/eventos/{id}")
    public EventoResponseDTO editar(@PathVariable Long id, @Valid @RequestBody EventoRequestDTO dto,
                                    @UsuarioActual UsuarioPrincipal usuario) {
        return eventoService.editar(id, dto, usuario);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    @PatchMapping("/eventos/{id}/estado")
    public EventoResponseDTO cambiarEstado(@PathVariable Long id, @Valid @RequestBody PeticionesDTO.CambioEstado dto,
                                           @UsuarioActual UsuarioPrincipal usuario) {
        return eventoService.cambiarEstado(id, dto.estado(), usuario);
    }
}
