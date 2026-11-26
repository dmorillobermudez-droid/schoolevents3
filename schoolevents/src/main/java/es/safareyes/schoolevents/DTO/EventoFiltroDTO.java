package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.Evento;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Filtros opcionales del listado (query params). */
public record EventoFiltroDTO(
        String texto, Long categoriaId, Long cursoId, Evento.Estado estado,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
}
