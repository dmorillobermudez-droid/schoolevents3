package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.Evento;

import java.time.LocalDateTime;
import java.util.List;

public record EventoResponseDTO(
        Long id, String titulo, String descripcion, String requisitos,
        LocalDateTime fechaInicio, LocalDateTime fechaFin, LocalDateTime fechaLimiteInscripcion,
        Integer aforo, Evento.Estado estado,
        CategoriaResponseDTO categoria, RespuestasDTO.Lugar lugar,
        String organizador, List<String> cursos,
        Integer plazasOcupadas, List<String> cambios) {

    /** El mapper no calcula plazas ni historial: se añaden después en el servicio. */
    public EventoResponseDTO conExtras(Integer plazasOcupadas, List<String> cambios) {
        return new EventoResponseDTO(id, titulo, descripcion, requisitos, fechaInicio, fechaFin, fechaLimiteInscripcion,
                aforo, estado, categoria, lugar, organizador, cursos, plazasOcupadas, cambios);
    }
}
