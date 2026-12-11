package tn.enicarthage.health.orchestrator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.repository.InstanceRepository;

/** Consultation des processus : contenu et rôles. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:consultation;DB_CLOSE_DELAY=-1",
        "services.dossier.url=http://localhost:1/ws/dossier",
        "services.portail.url=http://localhost:1",
        "services.tableau-de-bord.url=http://localhost:1/graphql",
        "services.telemetrie.adresse=localhost:1",
        "services.auth.url=http://localhost:1",
        "orchestrateur.cadence=1h"})
@AutoConfigureMockMvc
class ProcessusControllerTest {

    private static final String URI = "/api/orchestration/processus";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private InstanceRepository instances;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void lesInstancesSontListeesDeLaPlusRecenteALaPlusAncienne() throws Exception {
        Instant demain = Instant.now().plusSeconds(86400);
        instances.save(new InstanceProcessus(
                new AlerteRecue("B1", "PAT-0001", Gravite.MODEREE, "Tachycardie"), demain));
        instances.save(new InstanceProcessus(
                new AlerteRecue("B2", "PAT-0002", Gravite.CRITIQUE, "Chute"),
                demain.plusSeconds(60)));

        MockHttpServletResponse r = lire(URI, role("MEDECIN"));
        assertThat(r.getStatus()).isEqualTo(200);
        JsonNode liste = json.readTree(r.getContentAsByteArray());
        assertThat(liste.get(0).get("alerteId").asText()).isEqualTo("B2");
        assertThat(liste.get(1).get("alerteId").asText()).isEqualTo("B1");
        assertThat(liste.get(0).get("etape").asText()).isEqualTo("RECUE");
        assertThat(liste.get(0).has("ficheId")).isFalse();

        assertThat(lire(URI + "/B1", role("ADMINISTRATEUR")).getStatus()).isEqualTo(200);
        assertThat(lire(URI + "/inconnue", role("MEDECIN")).getStatus()).isEqualTo(404);
    }

    @Test
    void laConsultationEstReserveeAuMedecinEtALAdministrateur() throws Exception {
        assertThat(mvc.perform(get(URI)).andReturn().getResponse().getStatus()).isEqualTo(401);
        for (String autre : new String[] {"PATIENT", "INFIRMIER", "SERVICE"}) {
            assertThat(lire(URI, role(autre)).getStatus()).isEqualTo(403);
        }
        // Aucune écriture n'est possible
        assertThat(mvc.perform(post(URI).with(role("ADMINISTRATEUR"))).andReturn()
                .getResponse().getStatus()).isEqualTo(403);
    }

    private MockHttpServletResponse lire(String uri, RequestPostProcessor appelant)
            throws Exception {
        return mvc.perform(get(uri).with(appelant)).andReturn().getResponse();
    }

    private static RequestPostProcessor role(String nom) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + nom));
    }
}
