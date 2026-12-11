package tn.enicarthage.health.portal.config;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static tn.enicarthage.health.security.Roles.ADMINISTRATEUR;
import static tn.enicarthage.health.security.Roles.INFIRMIER;
import static tn.enicarthage.health.security.Roles.MEDECIN;
import static tn.enicarthage.health.security.Roles.PATIENT;
import static tn.enicarthage.health.security.Roles.SERVICE;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import tn.enicarthage.health.security.Jetons;

/**
 * Rôles par opération (conception, section 10). La règle « un patient ne voit que ses
 * données » dépend de la ressource demandée : elle est contrôlée dans les contrôleurs.
 * Tout ce qui n'est pas listé est refusé.
 */
@Configuration
@EnableWebSecurity
public class SecuriteConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http) throws Exception {
        return http
                // Sans état (règle RESTful n° 5) : ni session ni cookie, donc pas de CSRF
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Le contrat OpenAPI est public
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml",
                                "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // Médecins et créneaux
                        .requestMatchers(GET, "/api/portal/medecins/**", "/api/portal/creneaux/**")
                        .hasAnyRole(PATIENT, MEDECIN, ADMINISTRATEUR, SERVICE)
                        .requestMatchers(POST, "/api/portal/creneaux").hasRole(ADMINISTRATEUR)
                        // Profils et ordonnances
                        .requestMatchers(GET, "/api/portal/patients/*",
                                "/api/portal/patients/*/ordonnances")
                        .hasAnyRole(PATIENT, MEDECIN, SERVICE)
                        .requestMatchers(PATCH, "/api/portal/patients/*").hasRole(PATIENT)
                        // Rendez-vous : le patient ; le processus crée les urgences
                        .requestMatchers(POST, "/api/portal/rendez-vous")
                        .hasAnyRole(PATIENT, SERVICE)
                        .requestMatchers("/api/portal/rendez-vous/**").hasRole(PATIENT)
                        // Ambulances : demande, puis suivi par les soignants
                        .requestMatchers(POST, "/api/portal/ambulances")
                        .hasAnyRole(SERVICE, MEDECIN)
                        .requestMatchers(GET, "/api/portal/ambulances/*")
                        .hasAnyRole(MEDECIN, INFIRMIER)
                        .requestMatchers(PATCH, "/api/portal/ambulances/*")
                        .hasAnyRole(MEDECIN, INFIRMIER)
                        .anyRequest().denyAll())
                // 401 sans jeton valable, 403 si le rôle ne suffit pas (chapitre 5)
                .oauth2ResourceServer(o -> o.jwt(
                        j -> j.jwtAuthenticationConverter(Jetons.convertisseur())))
                .build();
    }
}
