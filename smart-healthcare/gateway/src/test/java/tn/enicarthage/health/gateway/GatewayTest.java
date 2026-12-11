package tn.enicarthage.health.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/**
 * Routage et premier contrôle de sécurité. Un petit serveur HTTP remplace tous les services
 * et note ce qu'il reçoit. Les demandes passent par le réseau jusqu'à la Gateway démarrée :
 * le routage et le contrôle CORS ont besoin de l'adresse et de l'en-tête Host réels.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayTest {

    private static final List<String> RECUES = new CopyOnWriteArrayList<>();
    private static final HttpServer SERVICE = demarrer();

    @LocalServerPort
    private int port;

    private WebTestClient client;

    @MockitoBean
    private ReactiveJwtDecoder decodeur;

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry proprietes) {
        String adresse = "http://localhost:" + SERVICE.getAddress().getPort();
        for (String route : List.of("ROUTE_AUTH", "ROUTE_DOSSIER", "ROUTE_PORTAIL",
                "ROUTE_TABLEAU_DE_BORD", "ROUTE_ORCHESTRATEUR")) {
            proprietes.add(route, () -> adresse);
        }
    }

    @AfterAll
    static void arreter() {
        SERVICE.stop(0);
    }

    @BeforeEach
    void preparer() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
                // Le premier appel peut être lent sur certains postes
                .responseTimeout(Duration.ofSeconds(30)).build();
        RECUES.clear();
        when(decodeur.decode(anyString())).thenReturn(Mono.error(new BadJwtException("refusé")));
        when(decodeur.decode("valide")).thenReturn(Mono.just(Jwt.withTokenValue("valide")
                .header("alg", "RS256").subject("medecin").claim("role", "MEDECIN")
                .expiresAt(Instant.now().plusSeconds(60)).build()));
    }

    @Test
    void sansJetonLaDemandeNAtteintPasLeService() {
        client.get().uri("/api/portal/creneaux").exchange().expectStatus().isUnauthorized();
        client.post().uri("/graphql").exchange().expectStatus().isUnauthorized();
        client.post().uri("/ws/dossier").exchange().expectStatus().isUnauthorized();
        client.get().uri("/api/orchestration/processus").exchange()
                .expectStatus().isUnauthorized();
        assertThat(RECUES).isEmpty();
    }

    @Test
    void unJetonRefuseEstArreteALaGateway() {
        client.get().uri("/api/portal/creneaux").header("Authorization", "Bearer faux")
                .exchange().expectStatus().isUnauthorized();
        assertThat(RECUES).isEmpty();
    }

    @Test
    void avecUnJetonValideLaDemandeEstTransmiseAvecLeJeton() {
        client.get().uri("/api/portal/creneaux").header("Authorization", "Bearer valide")
                .header("Origin", "http://localhost:3000")
                .exchange().expectStatus().isOk();
        assertThat(RECUES).containsExactly(
                "GET /api/portal/creneaux auth=Bearer valide origine=null");
    }

    @Test
    void laConnexionEtLesContratsSontPublics() {
        client.post().uri("/api/auth/login").exchange().expectStatus().isOk();
        client.get().uri("/ws/dossier?wsdl").exchange().expectStatus().isOk();
        client.get().uri("/graphql/schema").exchange().expectStatus().isOk();
        client.get().uri("/docs/portail").exchange().expectStatus().isOk();
        assertThat(RECUES).extracting(ligne -> ligne.split(" auth=")[0]).containsExactly(
                "POST /api/auth/login", "GET /ws/dossier?wsdl", "GET /graphql/schema",
                "GET /v3/api-docs");
    }

    @Test
    void leClientWebPeutAppelerLaGatewayDepuisLeNavigateur() {
        client.options().uri("/api/portal/creneaux")
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization")
                .exchange().expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin",
                        "http://localhost:3000");
        client.options().uri("/api/portal/creneaux")
                .header("Origin", "http://autre.example")
                .header("Access-Control-Request-Method", "GET")
                .exchange().expectStatus().isForbidden();
        assertThat(RECUES).isEmpty();
    }

    private static HttpServer demarrer() {
        try {
            HttpServer serveur = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            serveur.createContext("/", echange -> {
                RECUES.add(echange.getRequestMethod() + " " + echange.getRequestURI()
                        + " auth=" + echange.getRequestHeaders().getFirst("Authorization")
                        + " origine=" + echange.getRequestHeaders().getFirst("Origin"));
                byte[] corps = "ok".getBytes(StandardCharsets.UTF_8);
                echange.sendResponseHeaders(200, corps.length);
                echange.getResponseBody().write(corps);
                echange.close();
            });
            serveur.start();
            return serveur;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
