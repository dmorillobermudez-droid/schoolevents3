package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.ParticipacionDto;
import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.Excepciones.ReglaNegocioException;
import es.safareyes.schoolevents.Modelos.Evento;
import es.safareyes.schoolevents.Modelos.Inscripcion;
import es.safareyes.schoolevents.Repositorios.InscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InformeService {

    private final InscripcionRepository inscripcionRepository;

    /** Asistentes CONFIRMADOS en eventos FINALIZADO, por categoría y curso y por mes. */
    @Transactional(readOnly = true)
    public RespuestasDTO.Informe participacion(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("La fecha 'hasta' no puede ser anterior a 'desde'");
        }
        var inicio = desde.atStartOfDay();
        var fin = hasta.plusDays(1).atStartOfDay();   // 'hasta' incluido

        List<ParticipacionDto> porCategoriaYCurso = inscripcionRepository.participacionPorCategoriaYCurso(
                Evento.Estado.FINALIZADO, Inscripcion.Asistencia.CONFIRMADA, inicio, fin);
        List<RespuestasDTO.ParticipacionMes> porMes = inscripcionRepository.participacionMensual(inicio, fin).stream()
                .map(v -> new RespuestasDTO.ParticipacionMes(v.getMes(), v.getCategoria(), v.getTotal())).toList();
        long total = porCategoriaYCurso.stream().mapToLong(ParticipacionDto::total).sum();
        return new RespuestasDTO.Informe(desde, hasta, total, porCategoriaYCurso, porMes);
    }
}
