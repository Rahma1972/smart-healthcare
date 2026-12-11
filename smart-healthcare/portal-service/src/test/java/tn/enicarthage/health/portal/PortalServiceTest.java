package tn.enicarthage.health.portal;

import static org.assertj.core.api.Assertions.assertThat;
import static tn.enicarthage.health.portal.Appelants.admin;
import static tn.enicarthage.health.portal.Appelants.medecin;
import static tn.enicarthage.health.portal.Appelants.patient;
import static tn.enicarthage.health.portal.Appelants.service;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class PortalServiceTest {

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void lesCreneauxSontDisponiblesEnJsonParDefaut() throws Exception {
        MockHttpServletResponse r = executer(get("/api/portal/creneaux"), patient("PAT-0001"));
        assertThat(r.getStatus()).isEqualTo(200);
        assertThat(r.getContentType()).startsWith("application/json");
        assertThat(corps(r).get("total").asInt()).isPositive();
    }

    @Test
    void laRepresentationXmlSuitLEnTeteAccept() throws Exception {
        MockHttpServletResponse r = executer(
                get("/api/portal/patients/PAT-0001").accept(MediaType.APPLICATION_XML),
                medecin());
        assertThat(r.getStatus()).isEqualTo(200);
        assertThat(r.getContentType()).startsWith("application/xml");
        assertThat(r.getContentAsString(StandardCharsets.UTF_8))
                .contains("<patient>", "<nom>Trabelsi</nom>", "<ordonnances>");
    }

    @Test
    void cycleCompletDUnRendezVous() throws Exception {
        long premier = creneauLibre(0);
        MockHttpServletResponse cree = envoyer(post("/api/portal/rendez-vous"),
                "{\"patientId\":\"PAT-0002\",\"creneauId\":" + premier + ",\"motif\":\"Contrôle\"}",
                patient("PAT-0002"));
        assertThat(cree.getStatus()).isEqualTo(201);
        String uri = cree.getHeader("Location");
        assertThat(corps(cree).at("/liens/self").asText()).isEqualTo(uri);
        assertThat(corps(cree).at("/liens/patient").asText())
                .isEqualTo("/api/portal/patients/PAT-0002");

        // Le même créneau ne peut pas être pris deux fois
        assertThat(envoyer(post("/api/portal/rendez-vous"),
                "{\"patientId\":\"PAT-0003\",\"creneauId\":" + premier + "}",
                patient("PAT-0003")).getStatus())
                .isEqualTo(409);

        long second = creneauLibre(0);
        MockHttpServletResponse modifie = envoyer(put(uri),
                "{\"creneauId\":" + second + ",\"motif\":\"Reporté\"}", patient("PAT-0002"));
        assertThat(modifie.getStatus()).isEqualTo(200);
        assertThat(corps(modifie).get("creneauId").asLong()).isEqualTo(second);
        assertThat(disponible(premier)).isTrue();

        assertThat(executer(delete(uri), patient("PAT-0002")).getStatus()).isEqualTo(204);
        assertThat(executer(get(uri), patient("PAT-0002")).getStatus()).isEqualTo(404);
        assertThat(disponible(second)).isTrue();
    }

    @Test
    void laReservationDUrgenceNeCreePasDeDoublon() throws Exception {
        String demande = "{\"patientId\":\"PAT-0001\",\"alerteId\":\"ALT-TEST-1\",\"motif\":\"Urgence\"}";
        MockHttpServletResponse premiere =
                envoyer(post("/api/portal/rendez-vous"), demande, service());
        MockHttpServletResponse rejouee =
                envoyer(post("/api/portal/rendez-vous"), demande, service());

        assertThat(premiere.getStatus()).isEqualTo(201);
        assertThat(rejouee.getStatus()).isEqualTo(200);
        assertThat(corps(rejouee).get("id").asLong()).isEqualTo(corps(premiere).get("id").asLong());
        assertThat(corps(premiere).get("urgence").asBoolean()).isTrue();
    }

    @Test
    void horsUrgenceLeCreneauEstObligatoire() throws Exception {
        assertThat(envoyer(post("/api/portal/rendez-vous"), "{\"patientId\":\"PAT-0001\"}",
                patient("PAT-0001")).getStatus()).isEqualTo(400);
    }

    @Test
    void miseAJourPartielleDuProfil() throws Exception {
        MockHttpServletResponse r = envoyer(patch("/api/portal/patients/PAT-0003"),
                "{\"telephone\":\"+216 22 111 222\"}", patient("PAT-0003"));
        assertThat(r.getStatus()).isEqualTo(200);
        assertThat(corps(r).get("telephone").asText()).isEqualTo("+216 22 111 222");
        assertThat(corps(r).get("ville").asText()).isEqualTo("La Marsa");
    }

    @Test
    void donneesRefusees() throws Exception {
        assertThat(envoyer(patch("/api/portal/patients/PAT-0001"), "{\"email\":\"abc\"}",
                patient("PAT-0001")).getStatus()).isEqualTo(400);
        assertThat(envoyer(patch("/api/portal/patients/PAT-0001"), "{\"nom\":\"Autre\"}",
                patient("PAT-0001")).getStatus()).isEqualTo(400);
        assertThat(executer(get("/api/portal/patients/PAT-9999"), medecin()).getStatus())
                .isEqualTo(404);
        assertThat(executer(get("/api/portal/patients/PAT-9999/ordonnances"), medecin())
                .getStatus()).isEqualTo(404);
    }

    @Test
    void historiqueDesOrdonnances() throws Exception {
        MockHttpServletResponse r = executer(get("/api/portal/patients/PAT-0001/ordonnances"),
                patient("PAT-0001"));
        assertThat(r.getStatus()).isEqualTo(200);
        assertThat(corps(r).at("/elements/0/prescriptions").size()).isEqualTo(2);
    }

    @Test
    void ouvertureDUnCreneauEtChevauchement() throws Exception {
        String demande = "{\"medecinId\":\"MED-0001\",\"debut\":\"2099-01-05T09:00:00\",\"dureeMinutes\":30}";
        assertThat(envoyer(post("/api/portal/creneaux"), demande, admin()).getStatus())
                .isEqualTo(201);
        assertThat(envoyer(post("/api/portal/creneaux"), demande, admin()).getStatus())
                .isEqualTo(409);
        assertThat(envoyer(post("/api/portal/creneaux"),
                "{\"medecinId\":\"MED-0001\",\"debut\":\"2099-01-05T11:00:00\"}", admin())
                .getStatus()).isEqualTo(400);
    }

    @Test
    void demandeEtSuiviDUneAmbulance() throws Exception {
        String demande = "{\"patientId\":\"PAT-0001\",\"alerteId\":\"ALT-TEST-2\",\"motif\":\"Chute\"}";
        MockHttpServletResponse premiere =
                envoyer(post("/api/portal/ambulances"), demande, service());
        assertThat(premiere.getStatus()).isEqualTo(201);
        assertThat(envoyer(post("/api/portal/ambulances"), demande, service()).getStatus())
                .isEqualTo(200);

        String uri = premiere.getHeader("Location");
        assertThat(envoyer(patch(uri), "{\"statut\":\"EN_ROUTE\"}", medecin()).getStatus())
                .isEqualTo(200);
        assertThat(envoyer(patch(uri), "{\"statut\":\"DEMANDEE\"}", medecin()).getStatus())
                .isEqualTo(409);
        assertThat(corps(executer(get(uri), medecin())).get("statut").asText())
                .isEqualTo("EN_ROUTE");
    }

    @Test
    void leContratOpenApiEstPublie() throws Exception {
        // Le contrat est public : aucun jeton
        MockHttpServletResponse r = mvc.perform(get("/v3/api-docs")).andReturn().getResponse();
        assertThat(r.getStatus()).isEqualTo(200);
        assertThat(r.getContentAsString(StandardCharsets.UTF_8))
                .contains("/api/portal/rendez-vous", "/api/portal/ambulances");
    }

    private MockHttpServletResponse executer(MockHttpServletRequestBuilder requete,
                                             RequestPostProcessor appelant) throws Exception {
        return mvc.perform(requete.with(appelant)).andReturn().getResponse();
    }

    private MockHttpServletResponse envoyer(MockHttpServletRequestBuilder requete, String corps,
                                            RequestPostProcessor appelant) throws Exception {
        return executer(requete.contentType(MediaType.APPLICATION_JSON)
                .content(corps.getBytes(StandardCharsets.UTF_8)), appelant);
    }

    private JsonNode corps(MockHttpServletResponse r) throws Exception {
        return json.readTree(r.getContentAsByteArray());
    }

    private long creneauLibre(int rang) throws Exception {
        return corps(executer(get("/api/portal/creneaux"), patient("PAT-0001")))
                .get("elements").get(rang).get("id").asLong();
    }

    private boolean disponible(long creneauId) throws Exception {
        return corps(executer(get("/api/portal/creneaux/" + creneauId), patient("PAT-0001")))
                .get("disponible").asBoolean();
    }
}
