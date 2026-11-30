package es.safareyes.schoolevents.Seguridad;

import es.safareyes.schoolevents.Excepciones.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

// 401 y 403 que ocurren en el filtro de seguridad, con el mismo formato ProblemDetail que el resto
@Component
@RequiredArgsConstructor
public class SecurityErrorHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper; //Sin ser tecnico esto es basicamente son mensajes pra los errores

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException ex) throws IOException {
        escribir(res, GlobalExceptionHandler.construir(HttpStatus.UNAUTHORIZED, "No autenticado",
                "Falta el token, no es válido o ha caducado", req.getRequestURI()));
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException ex) throws IOException {
        escribir(res, GlobalExceptionHandler.construir(HttpStatus.FORBIDDEN, "Acceso denegado",
                "Tu rol no permite realizar esta operación", req.getRequestURI()));
    }

    private void escribir(HttpServletResponse res, ProblemDetail pd) throws IOException {
        res.setStatus(pd.getStatus());
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(res.getOutputStream(), pd);
    }
}
