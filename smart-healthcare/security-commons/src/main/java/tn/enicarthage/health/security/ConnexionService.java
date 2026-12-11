package tn.enicarthage.health.security;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Clock;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Connexion d'un microservice à auth-service avec son compte de rôle SERVICE. */
public class ConnexionService implements Supplier<JetonService.Jeton> {
    private final RestClient http;
    private final String identifiant;
    private final String motDePasse;
    private final Clock horloge;

    /** @param http client dont l'adresse de base est celle d'auth-service */
    public ConnexionService(RestClient http, String identifiant, String motDePasse, Clock horloge) {
        this.http = http;
        this.identifiant = identifiant;
        this.motDePasse = motDePasse;
        this.horloge = horloge;
    }

    @Override
    public JetonService.Jeton get() {
        Reponse reponse = http.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(Map.of("identifiant", identifiant, "motDePasse", motDePasse))
                .retrieve()
                .body(Reponse.class);
        if (reponse == null || reponse.jeton() == null) {
            throw new IllegalStateException("Réponse de connexion sans jeton");
        }
        return new JetonService.Jeton(reponse.jeton(),
                horloge.instant().plusSeconds(reponse.expireDans()));
    }

    /** Seuls ces deux champs sont utiles ; les autres sont ignorés. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Reponse(String jeton, long expireDans) { }
}
