package tn.enicarthage.health.orchestrator.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Client REST du portail : POST d'une représentation JSON ; 201 ou 200 sont des succès. */
public class PortailRestClient implements PortailClient {
    /** Longueur maximale du motif acceptée par le portail. */
    private static final int LONGUEUR_MOTIF = 200;

    private final RestClient http;

    public PortailRestClient(RestClient http) {
        this.http = http;
    }

    @Override
    public String demanderAmbulance(String patientId, String alerteId, String motif) {
        // Sans adresse, le portail utilise celle du profil du patient
        return creer("/api/portal/ambulances",
                new Demande(patientId, alerteId, limiter(motif)));
    }

    @Override
    public String reserverUrgence(String patientId, String alerteId, String motif) {
        // Sans creneauId, le portail choisit le premier créneau libre
        return creer("/api/portal/rendez-vous",
                new Demande(patientId, alerteId, limiter(motif)));
    }

    private String creer(String chemin, Demande demande) {
        Ressource ressource;
        try {
            ressource = http.post()
                    .uri(chemin)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(demande)
                    .retrieve()
                    .body(Ressource.class);
        } catch (HttpClientErrorException e) {
            int code = e.getStatusCode().value();
            if (code == HttpStatus.BAD_REQUEST.value()
                    || code == HttpStatus.UNPROCESSABLE_ENTITY.value()) {
                throw new RefusDefinitifException(
                        "Demande refusée par le portail : " + e.getResponseBodyAsString(), e);
            }
            // 409 (aucun créneau libre, modification simultanée) peut réussir plus tard
            throw new ServiceIndisponibleException("portail", "réponse " + code, e);
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException("portail", e.getMessage(), e);
        }
        if (ressource == null || ressource.id() == null) {
            throw new ServiceIndisponibleException("portail", "réponse sans identifiant", null);
        }
        return ressource.id();
    }

    private static String limiter(String motif) {
        return motif.length() <= LONGUEUR_MOTIF ? motif : motif.substring(0, LONGUEUR_MOTIF);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Demande(String patientId, String alerteId, String motif) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ressource(String id) {
    }
}
