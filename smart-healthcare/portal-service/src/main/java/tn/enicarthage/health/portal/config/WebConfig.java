package tn.enicarthage.health.portal.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** Sans préférence exprimée dans l'en-tête Accept, la réponse est en JSON. */
    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer.defaultContentType(MediaType.APPLICATION_JSON);
    }

    @Bean
    Clock horloge() {
        return Clock.systemDefaultZone();
    }

    @Bean
    OpenAPI documentation() {
        // Chapitre 2 : le contrat précise aussi les mécanismes de sécurité
        return new OpenAPI()
                .info(new Info()
                        .title("Portail patient et rendez-vous")
                        .version("1.0.0")
                        .description("Service REST de la plateforme Smart Healthcare. "
                                + "Données fictives. Chaque appel porte un jeton obtenu par "
                                + "POST /api/auth/login ; 401 sans jeton valable, 403 si le "
                                + "rôle ne permet pas l'opération."))
                .components(new Components().addSecuritySchemes("jeton", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("jeton"));
    }
}
