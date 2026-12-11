package tn.enicarthage.health.dossier;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

/** Envoie au service les mêmes messages SOAP que ceux à rejouer dans SOAPUI. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1")
class DossierServiceTest {

    /**
     * Remplace la vérification par auth-service : dans ces tests, le jeton est directement le
     * nom du rôle, et « faux » représente un jeton refusé.
     */
    @TestConfiguration
    static class JetonsDeTest {
        @Bean
        JwtDecoder decodeur() {
            return valeur -> {
                if ("faux".equals(valeur)) {
                    throw new BadJwtException("Jeton refusé");
                }
                return Jwt.withTokenValue(valeur).header("alg", "RS256")
                        .subject("test").claim("role", valeur).build();
            };
        }
    }

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void leWsdlDecritLesOperationsEtLesFautes() throws Exception {
        HttpResponse<String> reponse = http.send(
                HttpRequest.newBuilder(adresse("?wsdl")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(reponse.statusCode()).isEqualTo(200);
        assertThat(reponse.body()).contains("consulterDossier", "verifierDroitsCNAM",
                "emettreFeuilleDeSoins", "consulterHistorique", "comparerGaranties",
                "PatientInconnuFault", "RequeteInvalideFault", "enumeration");
    }

    @Test
    void consulterDossier() throws Exception {
        Reponse r = envoyer("01-consulter-dossier", "MEDECIN");
        assertThat(r.statut()).isEqualTo(200);
        assertThat(r.valeur("matriculeCnam")).isEqualTo("CNAM-00000001");
        assertThat(r.valeur("dateNaissance")).isEqualTo("1958-03-14");
    }

    @Test
    void droitsOuverts() throws Exception {
        Reponse r = envoyer("02-droits-ouverts", "ADMINISTRATEUR");
        assertThat(r.statut()).isEqualTo(200);
        assertThat(r.valeur("droitsValides")).isEqualTo("true");
        assertThat(r.valeur("tauxRemboursement")).isEqualTo("80");
    }

    @Test
    void droitsExpires() throws Exception {
        Reponse r = envoyer("03-droits-expires", "ADMINISTRATEUR");
        assertThat(r.statut()).isEqualTo(200);
        assertThat(r.valeur("droitsValides")).isEqualTo("false");
        assertThat(r.valeur("tauxRemboursement")).isEmpty();
    }

    @Test
    void emettreFeuilleDeSoins() throws Exception {
        Reponse r = envoyer("04-emettre-feuille", "ADMINISTRATEUR");
        assertThat(r.statut()).isEqualTo(200);
        assertThat(r.valeur("numero")).matches("FS-2026-[0-9]{6}");
        assertThat(r.valeur("montantTotal")).isEqualTo("102.000");
        assertThat(r.valeur("partCnam")).isEqualTo("81.600");
        assertThat(r.valeur("resteACharge")).isEqualTo("20.400");
        assertThat(r.valeur("empreinte")).matches("[0-9a-f]{64}");
    }

    @Test
    void consulterHistorique() throws Exception {
        Reponse r = envoyer("05-consulter-historique", "MEDECIN");
        assertThat(r.statut()).isEqualTo(200);
        assertThat(r.corps()).contains("CONS-CARD", "ECG", "2026-09-15");
    }

    @Test
    void comparerGaranties() throws Exception {
        Reponse r = envoyer("06-comparer-garanties", "ADMINISTRATEUR");
        assertThat(r.statut()).isEqualTo(200);
        assertThat(r.valeur("ecartPartCnam")).isEqualTo("12.600");
    }

    @Test
    void patientInconnu() throws Exception {
        Reponse r = envoyer("07-patient-inconnu", "MEDECIN");
        assertThat(r.statut()).isEqualTo(500);
        assertThat(r.corps()).contains("PatientInconnuFault", "PATIENT_INCONNU");
    }

    @Test
    void dateInvalide() throws Exception {
        Reponse r = envoyer("08-date-invalide", "ADMINISTRATEUR");
        assertThat(r.statut()).isEqualTo(500);
        assertThat(r.corps()).contains("RequeteInvalideFault", "REQUETE_INVALIDE");
    }

    @Test
    void messageNonConformeAuSchema() throws Exception {
        Reponse r = envoyer("09-lettre-cle-hors-liste", "ADMINISTRATEUR");
        assertThat(r.statut()).isEqualTo(500);
        assertThat(r.corps()).contains("Fault");
    }

    @Test
    void sansJetonOuAvecUnJetonRefuseLAppelEstRejete() throws Exception {
        assertThat(envoyer("01-consulter-dossier", null).statut()).isEqualTo(401);
        assertThat(envoyer("01-consulter-dossier", "faux").statut()).isEqualTo(401);
    }

    @Test
    void chaqueOperationExigeSonRole() throws Exception {
        assertThat(refusee("01-consulter-dossier", "PATIENT")).isTrue();
        assertThat(refusee("01-consulter-dossier", "ADMINISTRATEUR")).isTrue();
        assertThat(refusee("02-droits-ouverts", "MEDECIN")).isTrue();
        assertThat(refusee("04-emettre-feuille", "SERVICE")).isTrue();
        assertThat(refusee("05-consulter-historique", "INFIRMIER")).isTrue();
        assertThat(refusee("06-comparer-garanties", "MEDECIN")).isTrue();
    }

    @Test
    void leRoleServiceLitLeDossierLesDroitsEtLHistorique() throws Exception {
        assertThat(envoyer("01-consulter-dossier", "SERVICE").statut()).isEqualTo(200);
        assertThat(envoyer("02-droits-ouverts", "SERVICE").statut()).isEqualTo(200);
        assertThat(envoyer("05-consulter-historique", "SERVICE").statut()).isEqualTo(200);
    }

    /** Un refus de rôle est une SOAP Fault, sans aucune donnée du dossier. */
    private boolean refusee(String message, String role) throws Exception {
        Reponse r = envoyer(message, role);
        return r.statut() == 500 && r.corps().contains("Accès refusé")
                && !r.corps().contains("CNAM-0");
    }

    private URI adresse(String suffixe) {
        return URI.create("http://localhost:" + port + "/ws/dossier" + suffixe);
    }

    private Reponse envoyer(String nom, String jeton) throws IOException, InterruptedException {
        byte[] message;
        try (InputStream in = getClass().getResourceAsStream("/requetes/" + nom + ".xml")) {
            message = in.readAllBytes();
        }
        HttpRequest.Builder requete = HttpRequest.newBuilder(adresse(""))
                .header("Content-Type", "text/xml; charset=utf-8")
                .header("SOAPAction", "\"\"")
                .POST(HttpRequest.BodyPublishers.ofByteArray(message));
        if (jeton != null) {
            requete.header("Authorization", "Bearer " + jeton);
        }
        HttpResponse<String> reponse = http.send(requete.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Reponse(reponse.statusCode(), reponse.body());
    }

    private record Reponse(int statut, String corps) {
        /** Texte du premier élément portant ce nom, quel que soit son espace de noms. */
        String valeur(String element) {
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setNamespaceAware(true);
                Document doc = factory.newDocumentBuilder()
                        .parse(new InputSource(new StringReader(corps)));
                return XPathFactory.newInstance().newXPath()
                        .evaluate("(//*[local-name()='" + element + "'])[1]", doc);
            } catch (Exception e) {
                throw new AssertionError("Réponse XML illisible : " + corps, e);
            }
        }
    }
}
