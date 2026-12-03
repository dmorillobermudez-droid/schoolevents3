package es.safareyes.schoolevents.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import es.safareyes.schoolevents.Provisional.UsuarioActual;
import es.safareyes.schoolevents.Provisional.UsuarioActualResolver;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableScheduling
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class AppConfig {


    //R
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Europe/Madrid"));
    }

    static {
        // Swagger no debe pedir el UsuarioPrincipal como parámetro: lo rellena UsuarioActualResolver
        SpringDocUtils.getConfig().addAnnotationsToIgnore(UsuarioActual.class);
    }

    //bean es un objeto en Spring lo crea una vez luego lo "presta" a quien lo pida en su constructor
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    } //hace q la contraseña se encripte


    // TODO SEGURIDAD (paso 8): volver a poner el esquema "bearerAuth" (botón «Authorize» para el JWT)
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("SchoolEvents API").version("1.0.0")
                        .description("Eventos escolares: inscripciones con aforo, lista de espera, avisos y resultados. "
                                + "SIN SEGURIDAD: indica quién eres con la cabecera X-Usuario-Id (el id que devuelve /auth/login)."))
                .components(new Components());
    }

    /** PROVISIONAL: añade la cabecera X-Usuario-Id a todas las operaciones de Swagger. */
    @Bean
    public OperationCustomizer cabeceraUsuario() {
        return (operacion, metodo) -> operacion.addParametersItem(new HeaderParameter()
                .name(UsuarioActualResolver.CABECERA).required(false).schema(new IntegerSchema())
                .description("Id del usuario que hace la petición (1 = admin, 2-3 = organizadores, 4-14 = estudiantes)"));
    }
}
