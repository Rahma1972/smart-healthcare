package tn.enicarthage.health.dossier.config;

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


@Configuration
@EnableWebSecurity
public class SecuriteConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(lectureDuContrat()).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(
                        j -> j.jwtAuthenticationConverter(Jetons.convertisseur())))
                .build();
    }


    private static RequestMatcher lectureDuContrat() {
        return requete -> "GET".equals(requete.getMethod())
                && requete.getRequestURI().startsWith("/ws/")
                && (requete.getParameterMap().containsKey("wsdl")
                || requete.getParameterMap().containsKey("xsd"));
    }
}
