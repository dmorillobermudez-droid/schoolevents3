package es.safareyes.schoolevents.Provisional;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * PROVISIONAL (sin seguridad). Sustituye a @AuthenticationPrincipal mientras no hay Spring Security.
 * El usuario "actual" sale de la cabecera X-Usuario-Id: el servidor se cree lo que diga el cliente.
 * Cualquiera puede poner X-Usuario-Id: 1 y actuar como ADMIN. Ese es justo el problema que resuelve el JWT.
 *
 * TODO SEGURIDAD (paso 5): borrar este paquete y volver a @AuthenticationPrincipal.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface UsuarioActual {

    /** false en las rutas que eran públicas: si no llega la cabecera, el parámetro vale null. */
    boolean obligatorio() default true;
}
