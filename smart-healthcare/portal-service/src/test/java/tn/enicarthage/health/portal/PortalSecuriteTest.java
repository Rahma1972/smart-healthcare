package tn.enicarthage.health.portal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static tn.enicarthage.health.portal.Appelants.admin;
import static tn.enicarthage.health.portal.Appelants.infirmier;
import static tn.enicarthage.health.portal.Appelants.medecin;
import static tn.enicarthage.health.portal.Appelants.patient;
import static tn.enicarthage.health.portal.Appelants.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Les refus : 401 sans jeton valable, 403 quand le rôle ou le dossier ne convient pas. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:securite;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class PortalSecuriteTest {

    @Autowired
    private MockMvc mvc;
    /** Remplace la vérification de signature, qui demanderait auth-service. */
    @MockitoBean
    private JwtDecoder decodeur;

    @Test
    void sansJeton() throws Exception {
        assertThat(statut(get("/api/portal/creneaux"))).isEqualTo(401);
        assertThat(statut(get("/api/portal/patients/PAT-0001"))).isEqualTo(401);
    }

    @Test
    void jetonRefuse() throws Exception {
        when(decodeur.decode(anyString())).thenThrow(new BadJwtException("signature fausse"));
        assertThat(statut(get("/api/portal/creneaux").header("Authorization", "Bearer faux")))
                .isEqualTo(401);
    }

    @Test
    void leRoleEstLuDansLeJeton() throws Exception {
        when(decodeur.decode("jeton")).thenReturn(Jwt.withTokenValue("jeton")
                .header("alg", "RS256").subject("patient")
                .claim("role", "PATIENT").claim("patientId", "PAT-0001").build());

        assertThat(statut(get("/api/portal/patients/PAT-0001")
                .header("Authorization", "Bearer jeton"))).isEqualTo(200);
        assertThat(statut(get("/api/portal/patients/PAT-0002")
                .header("Authorization", "Bearer jeton"))).isEqualTo(403);
    }

    @Test
    void unPatientNAccedePasAuxDonneesDUnAutre() throws Exception {
        RequestPostProcessor autre = patient("PAT-0002");
        assertThat(statut(get("/api/portal/patients/PAT-0001").with(autre))).isEqualTo(403);
        assertThat(statut(get("/api/portal/patients/PAT-0001/ordonnances").with(autre)))
                .isEqualTo(403);
        assertThat(statut(get("/api/portal/rendez-vous?patientId=PAT-0001").with(autre)))
                .isEqualTo(403);
        assertThat(statut(json(patch("/api/portal/patients/PAT-0001"),
                "{\"ville\":\"Tunis\"}", autre))).isEqualTo(403);
        assertThat(statut(json(post("/api/portal/rendez-vous"),
                "{\"patientId\":\"PAT-0001\",\"creneauId\":1}", autre))).isEqualTo(403);
    }

    @Test
    void unPatientNeToucheNiNeLitLeRendezVousDUnAutre() throws Exception {
        long creneau = new ObjectMapper().readTree(mvc
                        .perform(get("/api/portal/creneaux").with(admin()))
                        .andReturn().getResponse().getContentAsByteArray())
                .get("elements").get(0).get("id").asLong();
        MockHttpServletResponse cree = mvc.perform(json(post("/api/portal/rendez-vous"),
                        "{\"patientId\":\"PAT-0001\",\"creneauId\":" + creneau + "}",
                        patient("PAT-0001")))
                .andReturn().getResponse();
        assertThat(cree.getStatus()).isEqualTo(201);
        String uri = cree.getHeader("Location");

        assertThat(statut(get(uri).with(patient("PAT-0002")))).isEqualTo(403);
        assertThat(statut(delete(uri).with(patient("PAT-0002")))).isEqualTo(403);
        assertThat(statut(get(uri).with(patient("PAT-0001")))).isEqualTo(200);
        assertThat(statut(delete(uri).with(patient("PAT-0001")))).isEqualTo(204);
    }

    @Test
    void lUrgenceEstReserveeAuProcessus() throws Exception {
        assertThat(statut(json(post("/api/portal/rendez-vous"),
                "{\"patientId\":\"PAT-0001\",\"alerteId\":\"ALT-X\"}", patient("PAT-0001"))))
                .isEqualTo(403);
        assertThat(statut(json(post("/api/portal/rendez-vous"),
                "{\"patientId\":\"PAT-0001\",\"creneauId\":1}", service()))).isEqualTo(403);
    }

    @Test
    void chaqueRoleASesOperations() throws Exception {
        String creneau = "{\"medecinId\":\"MED-0001\",\"debut\":\"2099-02-02T09:00:00\","
                + "\"dureeMinutes\":30}";
        assertThat(statut(json(post("/api/portal/creneaux"), creneau, medecin())))
                .isEqualTo(403);
        assertThat(statut(get("/api/portal/patients/PAT-0001").with(admin()))).isEqualTo(403);
        assertThat(statut(get("/api/portal/patients/PAT-0001").with(infirmier())))
                .isEqualTo(403);
        assertThat(statut(get("/api/portal/rendez-vous?patientId=PAT-0001").with(medecin())))
                .isEqualTo(403);
        assertThat(statut(json(patch("/api/portal/patients/PAT-0001"),
                "{\"ville\":\"Tunis\"}", medecin()))).isEqualTo(403);
        assertThat(statut(json(post("/api/portal/ambulances"),
                "{\"patientId\":\"PAT-0001\",\"alerteId\":\"ALT-Y\"}", infirmier())))
                .isEqualTo(403);
    }

    private int statut(MockHttpServletRequestBuilder requete) throws Exception {
        return mvc.perform(requete).andReturn().getResponse().getStatus();
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requete,
                                                      String corps,
                                                      RequestPostProcessor appelant) {
        return requete.contentType(MediaType.APPLICATION_JSON).content(corps).with(appelant);
    }
}
