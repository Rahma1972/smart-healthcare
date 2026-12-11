package tn.enicarthage.health.dashboard.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.server.WebSocketGraphQlInterceptor;
import org.springframework.graphql.server.support.AuthenticationExtractor;
import org.springframework.graphql.server.support.BearerTokenAuthenticationExtractor;
import org.springframework.graphql.server.webmvc.AuthenticationWebSocketInterceptor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;
import reactor.core.publisher.Mono;
import tn.enicarthage.health.security.Jetons;


@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecuriteConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.ASYNC)
                        .permitAll()
                        .requestMatchers(pagesPubliques()).permitAll()
                        .requestMatchers(ouvertureWebSocket()).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(
                        j -> j.jwtAuthenticationConverter(Jetons.convertisseur())))
                .build();
    }


    @Bean
    WebSocketGraphQlInterceptor jetonDesAbonnements(JwtDecoder decodeur) {
        AuthenticationExtractor porteur = new BearerTokenAuthenticationExtractor();
        AuthenticationExtractor obligatoire = message -> porteur.getAuthentication(message)
                .switchIfEmpty(Mono.error(
                        () -> new BadCredentialsException("Jeton absent de connection_init")));
        JwtAuthenticationProvider verification = new JwtAuthenticationProvider(decodeur);
        verification.setJwtAuthenticationConverter(Jetons.convertisseur());
        return new AuthenticationWebSocketInterceptor(
                obligatoire, new ProviderManager(verification));
    }

    private static RequestMatcher pagesPubliques() {
        return requete -> "GET".equals(requete.getMethod())
                && (requete.getRequestURI().startsWith("/graphiql")
                || requete.getRequestURI().equals("/graphql/schema"));
    }

    private static RequestMatcher ouvertureWebSocket() {
        return requete -> "GET".equals(requete.getMethod())
                && requete.getRequestURI().equals("/graphql")
                && "websocket".equalsIgnoreCase(requete.getHeader("Upgrade"));
    }
}
