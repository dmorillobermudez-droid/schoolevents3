package es.safareyes.schoolevents.Controladores;

import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.service.InformeService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/informes")
@RequiredArgsConstructor
public class InformeController {

    private final InformeService informeService;

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/participacion")
    public RespuestasDTO.Informe participacion(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return informeService.participacion(desde, hasta);
    }
}
