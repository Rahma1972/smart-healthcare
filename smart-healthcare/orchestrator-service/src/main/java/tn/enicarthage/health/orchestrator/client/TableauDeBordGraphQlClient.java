package tn.enicarthage.health.orchestrator.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.enicarthage.health.orchestrator.domain.DemandeFiche;
import tn.enicarthage.health.orchestrator.domain.Fiche;

/**
 * Client GraphQL : un seul point d'accès, requête et variables envoyées en POST
 * (chapitre 6). Les valeurs ne sont jamais concaténées dans le document.
 */
public class TableauDeBordGraphQlClient implements TableauDeBordClient {

    static final String INTERVENTIONS = """
            query Interventions($patientId: ID!) {
              interventions(patientId: $patientId) {
                id alerteId gravite type couverture statut referenceExterne
              }
            }
            """;

    static final String ENREGISTRER = """
            mutation Enregistrer($input: InterventionInput!) {
              enregistrerIntervention(input: $input) {
                id alerteId gravite type couverture statut referenceExterne
              }
            }
            """;

    private final RestClient http;

    public TableauDeBordGraphQlClient(RestClient http) {
        this.http = http;
    }

    @Override
    public List<Fiche> fiches(String patientId) {
        Donnees donnees = executer(INTERVENTIONS, Map.of("patientId", patientId));
        if (donnees.interventions() == null) {
            throw indisponible("réponse sans la liste des interventions", null);
        }
        return donnees.interventions();
    }

    @Override
    public Fiche enregistrer(DemandeFiche demande) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("patientId", demande.patientId());
        input.put("alerteId", demande.alerteId());
        input.put("gravite", demande.gravite());
        input.put("type", demande.type());
        input.put("couverture", demande.couverture());
        input.put("statut", demande.statut());
        input.put("referenceExterne", demande.referenceExterne());
        Donnees donnees = executer(ENREGISTRER, Map.of("input", input));
        if (donnees.enregistrerIntervention() == null) {
            throw indisponible("réponse sans la fiche enregistrée", null);
        }
        return donnees.enregistrerIntervention();
    }

    private Donnees executer(String document, Map<String, Object> variables) {
        Reponse reponse;
        try {
            reponse = http.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(Map.of("query", document, "variables", variables))
                    .retrieve()
                    .body(Reponse.class);
        } catch (RestClientException e) {
            throw indisponible(e.getMessage(), e);
        }
        // GraphQL répond 200 même en cas d'erreur : le champ errors doit être contrôlé
        if (reponse == null || reponse.data() == null
                || reponse.errors() != null && !reponse.errors().isEmpty()) {
            String detail = reponse == null || reponse.errors() == null
                    || reponse.errors().isEmpty()
                    ? "réponse vide" : reponse.errors().get(0).message();
            throw indisponible(detail, null);
        }
        return reponse.data();
    }

    private static ServiceIndisponibleException indisponible(String detail, Throwable cause) {
        return new ServiceIndisponibleException("tableau de bord", detail, cause);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Reponse(Donnees data, List<Erreur> errors) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Donnees(List<Fiche> interventions, Fiche enregistrerIntervention) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Erreur(String message) {
    }
}
