package tn.enicarthage.health.gateway;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/**
 * Premier contrôle : un jeton signé et non expiré est exigé, sauf pour la connexion, les
 * contrats et l'ouverture d'une connexion WebSocket.
 */
@Configuration
@EnableWebFluxSecurity
public class SecuriteConfig {

    @Bean
    SecurityWebFilterChain securite(ServerHttpSecurity http) {
        return http
                // Le jeton est dans un en-tête, jamais dans un cookie : CSRF sans objet
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(a -> a
                        .pathMatchers("/api/auth/login", "/api/auth/jwks").permitAll()
                        .pathMatchers(HttpMethod.GET, "/docs/**", "/graphql/schema",
                                "/actuator/health").permitAll()
                        .matchers(lectureDuWsdl()).permitAll()
                        .matchers(ouvertureWebSocket()).permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    CorsConfigurationSource cors(@Value("${gateway.origines}") List<String> origines) {
        CorsConfiguration regles = new CorsConfiguration();
        regles.setAllowedOrigins(origines);
        regles.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        regles.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT, "SOAPAction"));
        // L'adresse d'une ressource créée est lisible par le client web
        regles.setExposedHeaders(List.of(HttpHeaders.LOCATION));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", regles);
        return source;
    }

    /** Le WSDL et ses schémas sont le contrat public du service SOAP. */
    private static ServerWebExchangeMatcher lectureDuWsdl() {
        return echange -> {
            ServerHttpRequest requete = echange.getRequest();
            boolean contrat = HttpMethod.GET.equals(requete.getMethod())
                    && requete.getPath().value().startsWith("/ws/")
                    && (requete.getQueryParams().containsKey("wsdl")
                    || requete.getQueryParams().containsKey("xsd"));
            return contrat ? ServerWebExchangeMatcher.MatchResult.match()
                    : ServerWebExchangeMatcher.MatchResult.notMatch();
        };
    }

    /**
     * Un navigateur ne peut pas ajouter d'en-tête à l'ouverture d'un WebSocket : le jeton
     * arrive dans le premier message (connection_init), contrôlé par le tableau de bord.
     */
    private static ServerWebExchangeMatcher ouvertureWebSocket() {
        return echange -> {
            ServerHttpRequest requete = echange.getRequest();
            boolean ouverture = HttpMethod.GET.equals(requete.getMethod())
                    && "/graphql".equals(requete.getPath().value())
                    && "websocket".equalsIgnoreCase(requete.getHeaders().getUpgrade());
            return ouverture ? ServerWebExchangeMatcher.MatchResult.match()
                    : ServerWebExchangeMatcher.MatchResult.notMatch();
        };
    }
}
