package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.service.CatalogoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Detalle, alta y baja de lugares. El listado (GET /api/v1/lugares, endpoint 8 del enunciado)
 * sigue en EventoController.
 */
@RestController
@RequestMapping("/api/v1/lugares")
@RequiredArgsConstructor
public class LugarController {

    private final CatalogoService catalogoService;

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    @GetMapping("/{id}")
    public RespuestasDTO.Lugar obtener(@PathVariable Long id) {
        return catalogoService.lugar(id);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<RespuestasDTO.Lugar> crear(@Valid @RequestBody PeticionesDTO.NuevoLugar dto) {
        RespuestasDTO.Lugar creado = catalogoService.crearLugar(dto);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(location).body(creado);
    }

    // TODO SEGURIDAD (paso 6): @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        catalogoService.borrarLugar(id);
    }
}
