package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import es.safareyes.schoolevents.service.PublicacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Fotos: listado por evento y borrado. La subida (POST /publicaciones/{id}/fotos) y la descarga
 * (GET /fotos/{id}) siguen en PublicacionController.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FotoController {

    private final PublicacionService publicacionService;

    @GetMapping("/eventos/{id}/fotos")
    public List<RespuestasDTO.Foto> fotosDeEvento(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return publicacionService.fotosDeEvento(id, usuario);
    }

    @PreAuthorize("hasAnyRole('ORGANIZADOR','ESTUDIANTE','ADMIN')")
    @DeleteMapping("/fotos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal usuario) {
        publicacionService.borrarFoto(id, usuario);
    }
}
