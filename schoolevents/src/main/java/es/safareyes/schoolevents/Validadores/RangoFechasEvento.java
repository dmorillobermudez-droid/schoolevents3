package es.safareyes.schoolevents.Validadores;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** Validador propio a nivel de clase: fin > inicio y fecha límite de inscripción <= inicio. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RangoFechasEventoValidator.class)
@Documented
public @interface RangoFechasEvento {
    String message() default "El rango de fechas del evento no es válido";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
