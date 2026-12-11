package tn.enicarthage.health.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.enicarthage.health.dashboard.client.DossierClient;
import tn.enicarthage.health.dashboard.client.PortailClient;
import tn.enicarthage.health.dashboard.client.ServiceIndisponibleException;
import tn.enicarthage.health.dashboard.client.TelemetrieClient;
import tn.enicarthage.health.dashboard.domain.Alerte;
import tn.enicarthage.health.dashboard.domain.Constante;
import tn.enicarthage.health.dashboard.domain.DossierPatient;
import tn.enicarthage.health.dashboard.domain.Gravite;
import tn.enicarthage.health.dashboard.domain.Prescription;
import tn.enicarthage.health.dashboard.repository.InterventionRepository;

/** La couche GraphQL : schéma, resolvers et erreurs partielles. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:graphql;DB_CLOSE_DELAY=-1",
        "dashboard.demo.interventions=false"})
@AutoConfigureGraphQlTester
// Les contrôles de rôle sont testés dans DashboardSecuriteTest
@WithMockUser(roles = {"MEDECIN", "SERVICE"})
class DashboardGraphQlTest {

    @Autowired
    private GraphQlTester graphql;
    @Autowired
    private InterventionRepository fiches;

    @MockitoBean
    private DossierClient dossiers;
    @MockitoBean
    private PortailClient portail;
    @MockitoBean
    private TelemetrieClient telemetrie;

    @BeforeEach
    void vider() {
        fiches.deleteAll();
    }

    @Test
    void uneSeuleRequeteRassembleLaFiche() {
        simulerLeDossier();
        when(portail.prescriptions("PAT-0001")).thenReturn(List.of(
                new Prescription("1", "Antihypertenseur-A", "1/j", null)));
        Constante mesure = new Constante("PAT-0001", 152, 97, 18, false, "2026-11-29T10:00:00Z");
        when(telemetrie.dernieresConstantes("PAT-0001")).thenReturn(Optional.of(mesure));
        when(telemetrie.alertesRecentes("PAT-0001", 5)).thenReturn(List.of(
                new Alerte("A1", "PAT-0001", Gravite.CRITIQUE, "Tachycardie", mesure)));

        GraphQlTester.Response reponse = graphql.document("""
                {
                  patient(id: "PAT-0001") {
                    nom niveauRisque
                    traitementEnCours { medicament }
                    dernieresConstantes { frequenceCardiaque }
                    alertesRecentes { gravite motif }
                  }
                }
                """).execute();

        reponse.path("patient.nom").entity(String.class).isEqualTo("Demo-A");
        reponse.path("patient.niveauRisque").entity(String.class).isEqualTo("ELEVE");
        reponse.path("patient.traitementEnCours[0].medicament")
                .entity(String.class).isEqualTo("Antihypertenseur-A");
        reponse.path("patient.dernieresConstantes.frequenceCardiaque")
                .entity(Integer.class).isEqualTo(152);
        reponse.path("patient.alertesRecentes[0].gravite")
                .entity(String.class).isEqualTo("CRITIQUE");
    }

    @Test
    void unServiceArreteNeVidePasTouteLaFiche() {
        simulerLeDossier();
        when(portail.prescriptions("PAT-0001"))
                .thenThrow(new ServiceIndisponibleException("portail", null));

        graphql.document("""
                { patient(id: "PAT-0001") { nom traitementEnCours { medicament } } }
                """)
                .execute()
                .errors()
                .satisfy(erreurs -> {
                    assertThat(erreurs).hasSize(1);
                    assertThat(erreurs.get(0).getExtensions()).containsEntry("service", "portail");
                })
                .path("patient.nom").entity(String.class).isEqualTo("Demo-A")
                .path("patient.traitementEnCours").valueIsNull();
    }

    @Test
    void unChampNonDemandeNeDeclencheAucunAppel() {
        graphql.document("""
                { patients(filtre: {niveauRisque: ELEVE}) { id serviceHospitalier } }
                """)
                .execute()
                .path("patients[*].id").entityList(String.class).containsExactly("PAT-0001");

        verifyNoInteractions(dossiers, portail, telemetrie);
    }

    @Test
    void laMutationCreeLaFicheEnrichie() {
        graphql.document("""
                mutation {
                  enregistrerIntervention(input: {
                    patientId: "PAT-0002", alerteId: "A2", gravite: CRITIQUE,
                    type: AMBULANCE, couverture: VALIDEE, statut: OUVERTE
                  }) { statut patient { serviceHospitalier } }
                }
                """)
                .execute()
                .path("enregistrerIntervention.statut").entity(String.class).isEqualTo("OUVERTE")
                .path("enregistrerIntervention.patient.serviceHospitalier")
                .entity(String.class).isEqualTo("Pneumologie");

        graphql.document("{ interventions(statut: OUVERTE) { alerteId } }")
                .execute()
                .path("interventions[*].alerteId").entityList(String.class).containsExactly("A2");
    }

    @Test
    void uneInterventionInconnueDonneUneErreurNotFound() {
        graphql.document("mutation { cloturerIntervention(id: \"inconnue\") { id } }")
                .execute()
                .errors()
                .satisfy(erreurs -> assertThat(erreurs)
                        .singleElement()
                        .satisfies(e -> assertThat(e.getExtensions())
                                .containsEntry("code", "INTROUVABLE")));
    }

    private void simulerLeDossier() {
        when(dossiers.dossier("PAT-0001")).thenReturn(Optional.of(new DossierPatient(
                "Demo-A", "Amine", "1958-03-14", "O+", List.of("Pénicilline"),
                List.of("Hypertension"))));
    }
}
