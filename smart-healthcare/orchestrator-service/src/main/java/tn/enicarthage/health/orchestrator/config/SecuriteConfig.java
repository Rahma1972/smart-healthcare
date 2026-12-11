package tn.enicarthage.health.orchestrator.config;

import static tn.enicarthage.health.security.Roles.ADMINISTRATEUR;
import static tn.enicarthage.health.security.Roles.MEDECIN;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;
import tn.enicarthage.health.security.Jetons;

/** Consultation des processus : médecin et administrateur. */
@Configuration
@EnableWebSecurity
public class SecuriteConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http) throws Exception {
        return http
                // Le jeton est dans un en-tête, jamais dans un cookie : CSRF sans objet
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(santeEtContrat()).permitAll()
                        .requestMatchers(lectureDesProcessus())
                        .hasAnyRole(MEDECIN, ADMINISTRATEUR)
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(
                        j -> j.jwtAuthenticationConverter(Jetons.convertisseur())))
                .build();
    }

    @Bean
    OpenAPI documentation() {
        return new OpenAPI()
                .info(new Info()
                        .title("Processus de prise en charge d'une alerte")
                        .version("1.0.0")
                        .description("Consultation en lecture, réservée aux rôles MEDECIN et "
                                + "ADMINISTRATEUR. Données fictives."))
                .components(new Components().addSecuritySchemes("jeton", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("jeton"));
    }

    // Règles écrites en code : avec la servlet CXF à côté de celle de Spring MVC, un motif
    // sous forme de texte serait ambigu

    private static RequestMatcher santeEtContrat() {
        return requete -> {
            String chemin = requete.getRequestURI();
            return "GET".equals(requete.getMethod())
                    && (chemin.equals("/actuator/health")
                    || chemin.startsWith("/v3/api-docs")
                    || chemin.startsWith("/swagger-ui"));
        };
    }

    private static RequestMatcher lectureDesProcessus() {
        return requete -> {
            String chemin = requete.getRequestURI();
            return "GET".equals(requete.getMethod())
                    && (chemin.equals("/api/orchestration/processus")
                    || chemin.startsWith("/api/orchestration/processus/"));
        };
    }
}
