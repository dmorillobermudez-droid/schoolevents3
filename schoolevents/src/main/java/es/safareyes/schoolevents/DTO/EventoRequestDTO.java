package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Validadores.RangoFechasEvento;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.Set;

@RangoFechasEvento
public record EventoRequestDTO(
        @NotBlank @Size(max = 150) String titulo,
        @NotBlank @Size(max = 2000) String descripcion,
        @Size(max = 1000) String requisitos,
        @NotNull LocalDateTime fechaInicio,
        @NotNull LocalDateTime fechaFin,
        LocalDateTime fechaLimiteInscripcion,
        @Positive Integer aforo,
        @NotNull Long categoriaId,
        @NotNull Long lugarId,
        Set<Long> cursoIds) {
}
