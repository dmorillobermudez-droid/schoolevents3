package es.safareyes.schoolevents.Validadores;

import es.safareyes.schoolevents.DTO.EventoRequestDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RangoFechasEventoValidator implements ConstraintValidator<RangoFechasEvento, EventoRequestDTO> {

    @Override
    public boolean isValid(EventoRequestDTO r, ConstraintValidatorContext ctx) {
        if (r == null) {
            return true;
        }
        boolean valido = true;
        ctx.disableDefaultConstraintViolation();
        if (r.fechaInicio() != null && r.fechaFin() != null && !r.fechaFin().isAfter(r.fechaInicio())) {
            ctx.buildConstraintViolationWithTemplate("La fecha de fin debe ser posterior a la de inicio")
                    .addPropertyNode("fechaFin").addConstraintViolation();
            valido = false;
        }
        if (r.fechaInicio() != null && r.fechaLimiteInscripcion() != null
                && r.fechaLimiteInscripcion().isAfter(r.fechaInicio())) {
            ctx.buildConstraintViolationWithTemplate("La fecha límite de inscripción no puede ser posterior al inicio")
                    .addPropertyNode("fechaLimiteInscripcion").addConstraintViolation();
            valido = false;
        }
        return valido;
    }
}
