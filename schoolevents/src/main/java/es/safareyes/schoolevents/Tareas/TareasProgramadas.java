package es.safareyes.schoolevents.Tareas;

import es.safareyes.schoolevents.service.EventoService;
import es.safareyes.schoolevents.service.InscripcionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Sin lógica propia: solo llama a los servicios. El cron está en application.yml (app.scheduling.cron). */
@Slf4j
@Component
@RequiredArgsConstructor
public class TareasProgramadas {

    private final InscripcionService inscripcionService;
    private final EventoService eventoService;

    @Scheduled(cron = "${app.scheduling.cron}", zone = "Europe/Madrid")
    public void ejecutar() {
        try {
            log.info("[tarea] recordatorios enviados: {}", inscripcionService.enviarRecordatorios());
            log.info("[tarea] eventos pasados a FINALIZADO: {}", eventoService.finalizarEventosTerminados());
        } catch (RuntimeException e) {
            log.error("[tarea] error", e);
        }
    }
}
