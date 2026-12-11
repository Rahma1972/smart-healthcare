package tn.enicarthage.health.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.enicarthage.health.dashboard.client.DossierClient;
import tn.enicarthage.health.dashboard.client.PortailClient;
import tn.enicarthage.health.dashboard.client.TelemetrieClient;
import tn.enicarthage.health.dashboard.domain.DossierPatient;

/** Le rôle est contrôlé champ par champ ; un champ refusé n'appelle aucun service. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:securite;DB_CLOSE_DELAY=-1",
        "dashboard.demo.interventions=false"})
@AutoConfigureGraphQlTester
class DashboardSecuriteTest {

    private static final String ENREGISTRER = """
            mutation {
              enregistrerIntervention(input: {
                patientId: "PAT-0001", alerteId: "A-SEC", gravite: CRITIQUE,
                type: AMBULANCE, couverture: VALIDEE, statut: OUVERTE
              }) { id }
            }
            """;

    @Autowired
    private GraphQlTester graphql;

    @MockitoBean
    private DossierClient dossiers;
    @MockitoBean
    private PortailClient portail;
    @MockitoBean
    private TelemetrieClient telemetrie;

    @Test
    @WithMockUser(roles = "INFIRMIER")
    void lInfirmierVoitLIdentiteMaisPasLHistoriqueNiLeTraitement() {
        when(dossiers.dossier("PAT-0001")).thenReturn(Optional.of(new DossierPatient(
                "Demo-A", "Amine", "1958-03-14", "O+", List.of(), List.of())));

        graphql.document("""
                {
                  patient(id: "PAT-0001") {
                    nom historiqueSoins { code } traitementEnCours { medicament }
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(erreurs -> {
                    assertThat(erreurs).hasSize(2);
                    assertThat(erreurs).allSatisfy(e ->
                            assertThat(e.getErrorType()).isEqualTo(ErrorType.FORBIDDEN));
                })
                .path("patient.nom").entity(String.class).isEqualTo("Demo-A")
                .path("patient.historiqueSoins").valueIsNull()
                .path("patient.traitementEnCours").valueIsNull();

        // Les services protégés n'ont pas été interrogés
        verify(dossiers).dossier("PAT-0001");
        verifyNoInteractions(portail);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRATEUR")
    void lAdministrateurListeLesPatientsSansOuvrirUneFiche() {
        graphql.document("{ patients { id niveauRisque } }")
                .execute()
                .path("patients").entityList(Object.class).hasSizeGreaterThan(0);

        refusee("{ patient(id: \"PAT-0001\") { id } }");
    }

    @Test
    @WithMockUser(roles = "PATIENT")
    void unPatientNAPasAccesAuTableauDeBord() {
        refusee("{ patients { id } }");
        refusee("{ patient(id: \"PAT-0001\") { id } }");
        refusee("{ interventions { id } }");
        refusee(ENREGISTRER);
        verifyNoInteractions(dossiers, portail, telemetrie);
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void seulLeProcessusPublieUneFiche() {
        refusee(ENREGISTRER);
    }

    @Test
    @WithMockUser(roles = "SERVICE")
    void leProcessusPublieMaisNeCloturePasEtNeLitPasLesPatients() {
        graphql.document(ENREGISTRER).execute()
                .path("enregistrerIntervention.id").hasValue();
        refusee("mutation { cloturerIntervention(id: \"1\") { id } }");
        refusee("{ patients { id } }");
    }

    @Test
    @WithAnonymousUser
    void sansUtilisateurLaReponseEstNonAuthentifie() {
        graphql.document("{ patients { id } }")
                .execute()
                .errors()
                .satisfy(erreurs -> assertThat(erreurs).singleElement().satisfies(e ->
                        assertThat(e.getErrorType()).isEqualTo(ErrorType.UNAUTHORIZED)));
    }

    private void refusee(String document) {
        graphql.document(document)
                .execute()
                .errors()
                .satisfy(erreurs -> assertThat(erreurs).isNotEmpty().allSatisfy(e ->
                        assertThat(e.getErrorType()).isEqualTo(ErrorType.FORBIDDEN)));
    }
}
