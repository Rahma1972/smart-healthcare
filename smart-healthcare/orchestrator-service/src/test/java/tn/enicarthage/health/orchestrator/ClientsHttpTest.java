package tn.enicarthage.health.orchestrator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tn.enicarthage.health.orchestrator.client.PortailRestClient;
import tn.enicarthage.health.orchestrator.client.RefusDefinitifException;
import tn.enicarthage.health.orchestrator.client.ServiceIndisponibleException;
import tn.enicarthage.health.orchestrator.client.TableauDeBordGraphQlClient;
import tn.enicarthage.health.orchestrator.domain.DemandeFiche;
import tn.enicarthage.health.orchestrator.domain.Fiche;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.orchestrator.domain.StatutCouverture;
import tn.enicarthage.health.orchestrator.domain.StatutIntervention;
import tn.enicarthage.health.orchestrator.domain.TypeIntervention;

/** Les clients REST et GraphQL face à des réponses HTTP simulées. */
class ClientsHttpTest {
    private static final String AMBULANCES = "http://portail/api/portal/ambulances";
    private static final String GRAPHQL = "http://tableau/graphql";

    private final RestClient.Builder pourPortail = RestClient.builder().baseUrl("http://portail");
    private final MockRestServiceServer fauxPortail =
            MockRestServiceServer.bindTo(pourPortail).build();
    private final PortailRestClient portail = new PortailRestClient(pourPortail.build());

    private final RestClient.Builder pourTableau = RestClient.builder().baseUrl(GRAPHQL);
    private final MockRestServiceServer fauxTableau =
            MockRestServiceServer.bindTo(pourTableau).build();
    private final TableauDeBordGraphQlClient tableau =
            new TableauDeBordGraphQlClient(pourTableau.build());

    @Test
    void lAmbulanceCreeeDonneSonIdentifiant() {
        fauxPortail.expect(requestTo(AMBULANCES))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.patientId").value("PAT-0001"))
                .andExpect(jsonPath("$.alerteId").value("A1"))
                .andExpect(jsonPath("$.motif").value("x".repeat(200)))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\": 7, \"statut\": \"DEMANDEE\"}"));

        assertThat(portail.demanderAmbulance("PAT-0001", "A1", "x".repeat(250))).isEqualTo("7");
    }

    @Test
    void unRendezVousDejaReserveEstAussiUnSucces() {
        fauxPortail.expect(requestTo("http://portail/api/portal/rendez-vous"))
                .andExpect(content().json(
                        "{\"patientId\":\"PAT-0001\",\"alerteId\":\"A1\",\"motif\":\"m\"}"))
                .andRespond(withSuccess("{\"id\": 3}", MediaType.APPLICATION_JSON));

        assertThat(portail.reserverUrgence("PAT-0001", "A1", "m")).isEqualTo("3");
    }

    @Test
    void uneDemandeIncorrecteEstUnRefusDefinitif() {
        fauxPortail.expect(requestTo(AMBULANCES))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> portail.demanderAmbulance("PAT-9999", "A1", "m"))
                .isInstanceOf(RefusDefinitifException.class);
    }

    @Test
    void unConflitPourraReussirPlusTard() {
        fauxPortail.expect(requestTo(AMBULANCES)).andRespond(withStatus(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> portail.demanderAmbulance("PAT-0001", "A1", "m"))
                .isInstanceOf(ServiceIndisponibleException.class);
    }

    @Test
    void uneErreurDuPortailEstUnePanne() {
        fauxPortail.expect(requestTo(AMBULANCES)).andRespond(withServerError());

        assertThatThrownBy(() -> portail.demanderAmbulance("PAT-0001", "A1", "m"))
                .isInstanceOf(ServiceIndisponibleException.class);
    }

    @Test
    void lesFichesSontLuesAvecUneVariable() {
        fauxTableau.expect(requestTo(GRAPHQL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.variables.patientId").value("PAT-0001"))
                .andRespond(withSuccess("""
                        {"data": {"interventions": [
                          {"id": "F1", "alerteId": "A1", "gravite": "CRITIQUE",
                           "type": "AMBULANCE", "couverture": "VALIDEE", "statut": "OUVERTE",
                           "referenceExterne": "7"}]}}
                        """, MediaType.APPLICATION_JSON));

        assertThat(tableau.fiches("PAT-0001")).containsExactly(new Fiche("F1", "A1",
                Gravite.CRITIQUE, TypeIntervention.AMBULANCE, StatutCouverture.VALIDEE,
                StatutIntervention.OUVERTE, "7"));
    }

    @Test
    void laMutationTransmetLaFicheDansLesVariables() {
        fauxTableau.expect(requestTo(GRAPHQL))
                .andExpect(jsonPath("$.variables.input.statut").value("INCOMPLETE"))
                .andExpect(jsonPath("$.variables.input.couverture").value("A_REGULARISER"))
                .andRespond(withSuccess("""
                        {"data": {"enregistrerIntervention":
                          {"id": "F1", "alerteId": "A1", "gravite": "MODEREE",
                           "type": "RENDEZ_VOUS", "couverture": "A_REGULARISER",
                           "statut": "INCOMPLETE", "referenceExterne": null}}}
                        """, MediaType.APPLICATION_JSON));

        Fiche fiche = tableau.enregistrer(new DemandeFiche("PAT-0001", "A1", Gravite.MODEREE,
                TypeIntervention.RENDEZ_VOUS, StatutCouverture.A_REGULARISER,
                StatutIntervention.INCOMPLETE, null));

        assertThat(fiche.id()).isEqualTo("F1");
    }

    @Test
    void uneErreurGraphQlEnReponse200EstDetectee() {
        fauxTableau.expect(requestTo(GRAPHQL)).andRespond(withSuccess("""
                {"errors": [{"message": "base indisponible"}], "data": null}
                """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> tableau.fiches("PAT-0001"))
                .isInstanceOf(ServiceIndisponibleException.class)
                .hasMessageContaining("base indisponible");
    }
}
