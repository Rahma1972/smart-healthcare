package tn.enicarthage.health.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/** Connexion, contenu du jeton et vérification de sa signature avec la clé publiée. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:auth;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AuthServiceTest {

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void leJetonDUnPatientEstSigneEtPorteSonIdentifiant() throws Exception {
        MockHttpServletResponse r = connecter("patient", "patient-demo");
        assertThat(r.getStatus()).isEqualTo(200);
        JsonNode corps = json.readTree(r.getContentAsByteArray());
        assertThat(corps.get("type").asText()).isEqualTo("Bearer");
        assertThat(corps.get("expireDans").asLong()).isEqualTo(3600);
        assertThat(corps.get("patientId").asText()).isEqualTo("PAT-0001");

        Jwt jeton = verifier(corps.get("jeton").asText());
        assertThat(jeton.getSubject()).isEqualTo("patient");
        assertThat(jeton.getClaimAsString("role")).isEqualTo("PATIENT");
        assertThat(jeton.getClaimAsString("patientId")).isEqualTo("PAT-0001");
        assertThat(jeton.getExpiresAt()).isEqualTo(jeton.getIssuedAt().plusSeconds(3600));
    }

    @Test
    void chaqueCompteASonRole() throws Exception {
        assertThat(role("medecin", "medecin-demo")).isEqualTo("MEDECIN");
        assertThat(role("infirmier", "infirmier-demo")).isEqualTo("INFIRMIER");
        assertThat(role("admin", "admin-demo")).isEqualTo("ADMINISTRATEUR");
        assertThat(role("orchestrateur", "demo-secret-orchestrateur")).isEqualTo("SERVICE");
        assertThat(role("tableau-de-bord", "demo-secret-tableau-de-bord")).isEqualTo("SERVICE");
    }

    @Test
    void identifiantsRefusesSansPreciserLaRaison() throws Exception {
        MockHttpServletResponse faux = connecter("medecin", "autre");
        MockHttpServletResponse inconnu = connecter("personne", "medecin-demo");
        assertThat(faux.getStatus()).isEqualTo(401);
        assertThat(inconnu.getStatus()).isEqualTo(401);
        assertThat(faux.getContentAsString()).isEqualTo(inconnu.getContentAsString());
    }

    @Test
    void champManquant() throws Exception {
        assertThat(connecter("medecin", "").getStatus()).isEqualTo(400);
    }

    @Test
    void laClePriveeNEstJamaisPubliee() throws Exception {
        String cles = mvc.perform(get("/api/auth/jwks")).andReturn().getResponse()
                .getContentAsString();
        assertThat(json.readTree(cles).at("/keys/0/kty").asText()).isEqualTo("RSA");
        assertThat(json.readTree(cles).at("/keys/0").has("d")).isFalse();
        assertThat(json.readTree(cles).at("/keys/0").has("p")).isFalse();
    }

    private String role(String identifiant, String motDePasse) throws Exception {
        MockHttpServletResponse r = connecter(identifiant, motDePasse);
        assertThat(r.getStatus()).isEqualTo(200);
        return verifier(json.readTree(r.getContentAsByteArray()).get("jeton").asText())
                .getClaimAsString("role");
    }

    private MockHttpServletResponse connecter(String identifiant, String motDePasse)
            throws Exception {
        String corps = json.createObjectNode()
                .put("identifiant", identifiant)
                .put("motDePasse", motDePasse)
                .toString();
        return mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andReturn().getResponse();
    }

    /** Vérifie la signature comme le font les autres services, avec la seule clé publique. */
    private Jwt verifier(String jeton) throws Exception {
        String cles = mvc.perform(get("/api/auth/jwks")).andReturn().getResponse()
                .getContentAsString();
        RSAKey publique = JWKSet.parse(cles).getKeys().get(0).toRSAKey();
        return NimbusJwtDecoder.withPublicKey(publique.toRSAPublicKey()).build().decode(jeton);
    }
}
