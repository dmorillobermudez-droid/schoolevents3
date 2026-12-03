package es.safareyes.schoolevents.Provisional;

import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Repositorios.UsuarioRepository;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * PROVISIONAL (sin seguridad). Rellena los parámetros @UsuarioActual leyendo la cabecera X-Usuario-Id
 * y buscando ese usuario en la base de datos. No comprueba contraseña ni token: se fía del cliente.
 *
 * TODO SEGURIDAD (paso 5): este trabajo lo hará JwtAuthFilter a partir de un token firmado.
 */
@Component
@RequiredArgsConstructor
public class UsuarioActualResolver implements HandlerMethodArgumentResolver, WebMvcConfigurer {

    public static final String CABECERA = "X-Usuario-Id";

    private final UsuarioRepository usuarioRepository;

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(this);
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(UsuarioActual.class)
                && parameter.getParameterType().equals(UsuarioPrincipal.class);
    }

    @Override
    public UsuarioPrincipal resolveArgument(MethodParameter parameter, ModelAndViewContainer mav,
                                            NativeWebRequest request, WebDataBinderFactory binderFactory)
            throws ServletRequestBindingException {
        String valor = request.getHeader(CABECERA);
        if (valor == null || valor.isBlank()) {
            if (parameter.getParameterAnnotation(UsuarioActual.class).obligatorio()) {
                throw new MissingRequestHeaderException(CABECERA, parameter);   // 400
            }
            return null;   // ruta pública sin usuario
        }
        long id;
        try {
            id = Long.parseLong(valor.trim());
        } catch (NumberFormatException e) {
            throw new ServletRequestBindingException("La cabecera " + CABECERA + " debe ser un número");
        }
        return usuarioRepository.findById(id)
                .map(u -> new UsuarioPrincipal(u.getId(), u.getEmail(), u.getRol()))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id + " (cabecera " + CABECERA + ")"));
    }
}
