package es.safareyes.schoolevents.Excepciones;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Único punto donde se generan los errores, todos con el formato ProblemDetail (RFC 9457). */
@Slf4j
@RestControllerAdvice
public class                                                                                                                                                                        GlobalExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ResponseEntity<ProblemDetail> noEncontrado(RecursoNoEncontradoException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage(), req);
    }

    @ExceptionHandler(ConflictoException.class)
    ResponseEntity<ProblemDetail> conflicto(ConflictoException ex, HttpServletRequest req) {
        return error(HttpStatus.CONFLICT, "Conflicto", ex.getMessage(), req);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ResponseEntity<ProblemDetail> reglaNegocio(ReglaNegocioException ex, HttpServletRequest req) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "Regla de negocio incumplida", ex.getMessage(), req);
    }

    @ExceptionHandler(AccesoProhibidoException.class)
    ResponseEntity<ProblemDetail> prohibido(AccesoProhibidoException ex, HttpServletRequest req) {
        return error(HttpStatus.FORBIDDEN, "Acceso denegado", ex.getMessage(), req);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> accesoDenegado(AccessDeniedException ex, HttpServletRequest req) {
        return error(HttpStatus.FORBIDDEN, "Acceso denegado", "No tienes permisos para realizar esta operación", req);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> autenticacion(AuthenticationException ex, HttpServletRequest req) {
        return error(HttpStatus.UNAUTHORIZED, "No autenticado", "Credenciales incorrectas", req);
    }

    @ExceptionHandler(FicheroNoValidoException.class)
    ResponseEntity<ProblemDetail> fichero(FicheroNoValidoException ex, HttpServletRequest req) {
        String titulo = switch (ex.getEstado()) {
            case PAYLOAD_TOO_LARGE -> "Fichero demasiado grande";
            case UNSUPPORTED_MEDIA_TYPE -> "Tipo de fichero no permitido";
            default -> "Fichero no válido";
        };
        return error(ex.getEstado(), titulo, ex.getMessage(), req);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> demasiadoGrande(MaxUploadSizeExceededException ex, HttpServletRequest req) {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "Fichero demasiado grande",
                "El fichero supera el tamaño máximo de 5 MB", req);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ProblemDetail> tipoNoSoportado(HttpMediaTypeNotSupportedException ex, HttpServletRequest req) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado", ex.getMessage(), req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validacion(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<Map<String, String>> errores = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(fe -> errores.add(campo(fe.getField(), fe.getDefaultMessage())));
        ex.getBindingResult().getGlobalErrors().forEach(ge -> errores.add(campo(ge.getObjectName(), ge.getDefaultMessage())));
        ProblemDetail pd = construir(HttpStatus.BAD_REQUEST, "Validación fallida",
                "Hay " + errores.size() + " campo(s) con errores", req.getRequestURI());
        pd.setProperty("errores", errores);
        return respuesta(pd);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ProblemDetail> restricciones(ConstraintViolationException ex, HttpServletRequest req) {
        List<Map<String, String>> errores = ex.getConstraintViolations().stream()
                .map(v -> campo(v.getPropertyPath().toString(), v.getMessage())).toList();
        ProblemDetail pd = construir(HttpStatus.BAD_REQUEST, "Validación fallida", "Parámetros no válidos", req.getRequestURI());
        pd.setProperty("errores", errores);
        return respuesta(pd);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, MissingServletRequestPartException.class,
            PropertyReferenceException.class})
    ResponseEntity<ProblemDetail> peticionIncorrecta(Exception ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "Petición no válida", detalleLegible(ex), req);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemDetail> metodoNoPermitido(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido", ex.getMessage(), req);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> rutaInexistente(NoResourceFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, "Recurso no encontrado", "La ruta solicitada no existe", req);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> integridad(DataIntegrityViolationException ex, HttpServletRequest req) {
        log.warn("Violación de integridad: {}", ex.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, "Conflicto", "La operación viola una restricción de la base de datos", req);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> inesperado(Exception ex, HttpServletRequest req) {
        log.error("Error no controlado en {}", req.getRequestURI(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", "Se ha producido un error inesperado", req);
    }

    // ---------- utilidades ----------

    private ResponseEntity<ProblemDetail> error(HttpStatus estado, String titulo, String detalle, HttpServletRequest req) {
        return respuesta(construir(estado, titulo, detalle, req.getRequestURI()));
    }

    private ResponseEntity<ProblemDetail> respuesta(ProblemDetail pd) {
        return ResponseEntity.status(pd.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(pd);
    }

    /** Reutilizado por los manejadores de seguridad (401/403 que ocurren antes del controlador). */
    public static ProblemDetail construir(HttpStatus estado, String titulo, String detalle, String ruta) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(estado, detalle);
        pd.setTitle(titulo);
        pd.setInstance(URI.create(ruta));
        pd.setProperty("timestamp", LocalDateTime.now().withNano(0));
        return pd;
    }

    private static Map<String, String> campo(String campo, String mensaje) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("campo", campo);
        m.put("mensaje", mensaje);
        return m;
    }

    private static String detalleLegible(Exception ex) {
        if (ex instanceof MethodArgumentTypeMismatchException m) {
            return "El parámetro '" + m.getName() + "' tiene un valor no válido: " + m.getValue();
        }
        if (ex instanceof MissingServletRequestParameterException m) {
            return "Falta el parámetro obligatorio '" + m.getParameterName() + "'";
        }
        if (ex instanceof MissingServletRequestPartException m) {
            return "Falta la parte obligatoria '" + m.getRequestPartName() + "'";
        }
        if (ex instanceof PropertyReferenceException) {
            return "Criterio de ordenación no válido: " + ex.getMessage();
        }
        return "El cuerpo de la petición no es legible o tiene un formato incorrecto";
    }
}
