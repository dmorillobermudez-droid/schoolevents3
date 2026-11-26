package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import es.safareyes.schoolevents.service.PublicacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PublicacionController {

    private final PublicacionService publicacionService;

    @PreAuthorize("hasAnyRole('ORGANIZADOR','ESTUDIANTE','ADMIN')")
    @PostMapping("/eventos/{id}/publicaciones")
    public ResponseEntity<RespuestasDTO.Publicacion> crear(@PathVariable Long id,
                                                           @Valid @RequestBody PeticionesDTO.NuevaPublicacion dto,
                                                           @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(publicacionService.crear(id, dto.texto(), usuario));
    }

    @GetMapping("/eventos/{id}/publicaciones")
    public List<RespuestasDTO.Publicacion> listar(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return publicacionService.listar(id, usuario);
    }

    @PreAuthorize("hasAnyRole('ORGANIZADOR','ESTUDIANTE','ADMIN')")
    @PostMapping(value = "/publicaciones/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RespuestasDTO.Foto> subirFoto(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo,
                                                        @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(publicacionService.subirFoto(id, archivo, usuario));
    }

    @GetMapping("/fotos/{id}")
    public ResponseEntity<Resource> descargar(@PathVariable Long id) {
        var foto = publicacionService.descargar(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(foto.tipoContenido())).body(foto.recurso());
    }
}
