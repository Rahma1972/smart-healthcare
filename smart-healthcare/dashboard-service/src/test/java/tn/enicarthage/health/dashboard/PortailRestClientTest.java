package tn.enicarthage.health.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tn.enicarthage.health.dashboard.client.PortailRestClient;
import tn.enicarthage.health.dashboard.client.ServiceIndisponibleException;

/** Le client REST face à des réponses simulées du portail. */
class PortailRestClientTest {
    private static final String PATIENT = "http://portail/api/portal/patients/PAT-0001";

    private final RestClient.Builder constructeur = RestClient.builder().baseUrl("http://portail");
    private final MockRestServiceServer portail =
            MockRestServiceServer.bindTo(constructeur).build();
    private final PortailRestClient client = new PortailRestClient(constructeur.build());

    @Test
    void lesPrescriptionsDeToutesLesOrdonnancesSontReunies() {
        portail.expect(requestTo(PATIENT + "/ordonnances")).andRespond(withSuccess("""
                {"total": 2, "elements": [
                  {"id": 1, "medecinId": "MED-0001", "prescriptions": [
                    {"id": 10, "medicament": "A", "posologie": "1/j", "dateFin": "2027-01-31"}]},
                  {"id": 2, "prescriptions": [
                    {"id": 11, "medicament": "B", "posologie": "2/j", "dateFin": null}]}
                ]}
                """, MediaType.APPLICATION_JSON));

        assertThat(client.prescriptions("PAT-0001")).satisfiesExactly(
                a -> {
                    assertThat(a.id()).isEqualTo("10");
                    assertThat(a.dateFin()).isEqualTo(LocalDate.of(2027, 1, 31));
                },
                b -> assertThat(b.dateFin()).isNull());
    }

    @Test
    void unPatientInconnuDonneUnResultatVide() {
        portail.expect(requestTo(PATIENT)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(client.coordonnees("PAT-0001")).isEmpty();
    }

    @Test
    void uneErreurDuPortailEstSignaleeCommeUnePanne() {
        portail.expect(requestTo(PATIENT)).andRespond(withServerError());

        assertThatThrownBy(() -> client.coordonnees("PAT-0001"))
                .isInstanceOf(ServiceIndisponibleException.class);
    }
}
