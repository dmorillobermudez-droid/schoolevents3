package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.Inscripcion;
import jakarta.validation.constraints.NotNull;

public record InscripcionRequestDTO(@NotNull Inscripcion.Tipo tipo) {
}
