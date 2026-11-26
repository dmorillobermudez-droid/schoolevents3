package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.RespuestasDTO.NotificacionDTO;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import es.safareyes.schoolevents.service.NotificacionService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notificaciones")
@RequiredArgsConstructor
public class NotificacionController {

    private final NotificacionService notificacionService;

    @GetMapping
    public Page<NotificacionDTO> listar(@RequestParam(required = false) Boolean leida,
                                        @ParameterObject @PageableDefault(size = 20, sort = "creadaEn", direction = Sort.Direction.DESC) Pageable pageable,
                                        @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return notificacionService.listar(leida, pageable, usuario);
    }

    @PatchMapping("/{id}/leida")
    public NotificacionDTO marcarLeida(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return notificacionService.marcarLeida(id, usuario);
    }
}
