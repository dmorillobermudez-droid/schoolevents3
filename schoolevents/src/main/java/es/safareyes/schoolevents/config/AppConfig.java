package es.safareyes.schoolevents.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableScheduling
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class AppConfig {

    /** Reloj inyectable: los servicios no llaman a LocalDateTime.now() directamente. */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Europe/Madrid"));
    }

    /** Swagger con el botón «Authorize» para pegar el token JWT. */
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("SchoolEvents API").version("1.0.0")
                        .description("Eventos escolares: inscripciones con aforo, lista de espera, avisos y resultados. "
                                + "Pulsa «Authorize» e introduce el token de /auth/login."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
