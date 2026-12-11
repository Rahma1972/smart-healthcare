package tn.enicarthage.health.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.enicarthage.health.dashboard.client.DossierClient;
import tn.enicarthage.health.dashboard.client.PortailClient;
import tn.enicarthage.health.dashboard.client.ServiceIndisponibleException;
import tn.enicarthage.health.dashboard.client.TelemetrieClient;
import tn.enicarthage.health.dashboard.domain.Acte;
import tn.enicarthage.health.dashboard.domain.DemandeIntervention;
import tn.enicarthage.health.dashboard.domain.DossierPatient;
import tn.enicarthage.health.dashboard.domain.FiltrePatient;
import tn.enicarthage.health.dashboard.domain.Gravite;
import tn.enicarthage.health.dashboard.domain.Intervention;
import tn.enicarthage.health.dashboard.domain.NiveauRisque;
import tn.enicarthage.health.dashboard.domain.Prescription;
import tn.enicarthage.health.dashboard.domain.RequeteInvalideException;
import tn.enicarthage.health.dashboard.domain.StatutCouverture;
import tn.enicarthage.health.dashboard.domain.StatutIntervention;
import tn.enicarthage.health.dashboard.domain.TypeIntervention;
import tn.enicarthage.health.dashboard.repository.InterventionRepository;
import tn.enicarthage.health.dashboard.repository.SuiviCliniqueRepository;
import tn.enicarthage.health.dashboard.service.FichePatient;
import tn.enicarthage.health.dashboard.service.IntrouvableException;
import tn.enicarthage.health.dashboard.service.InterventionService;
import tn.enicarthage.health.dashboard.service.PatientService;

/** Règles du tableau de bord ; les trois services lus sont remplacés par des simulacres. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:regles;DB_CLOSE_DELAY=-1",
        "dashboard.demo.interventions=false"})
class DashboardServiceTest {

    @Autowired
    private PatientService patients;
    @Autowired
    private InterventionService interventions;
    @Autowired
    private InterventionRepository fiches;
    @Autowired
    private SuiviCliniqueRepository suivis;

    @MockitoBean
    private DossierClient dossiers;
    @MockitoBean
    private PortailClient portail;
    @MockitoBean
    private TelemetrieClient telemetrie;

    @BeforeEach
    void vider() {
        fiches.deleteAll();
        suivis.findById("PAT-0099").ifPresent(suivis::delete);
    }

    // ---------------------------------------------------------------- Filtrage

    @Test
    void sansFiltreTousLesPatientsSuivisSontRendus() {
        assertThat(patients.filtrer(null)).extracting(FichePatient::getId)
                .containsExactly("PAT-0001", "PAT-0002", "PAT-0003", "PAT-0004");
    }

    @Test
    void lesCriteresSeCombinentSansTenirCompteDeLaCasse() {
        assertThat(patients.filtrer(new FiltrePatient("cardiologie", null, null)))
                .extracting(FichePatient::getId).containsExactly("PAT-0001");
        assertThat(patients.filtrer(new FiltrePatient(null, "ASTHME", NiveauRisque.MODERE)))
                .extracting(FichePatient::getId).containsExactly("PAT-0002");
        assertThat(patients.filtrer(new FiltrePatient(null, null, NiveauRisque.MODERE)))
                .extracting(FichePatient::getId).containsExactly("PAT-0002", "PAT-0004");
        assertThat(patients.filtrer(new FiltrePatient("Cardiologie", "Asthme", null))).isEmpty();
    }

    @Test
    void unCritereVideNeFiltreRien() {
        assertThat(patients.filtrer(new FiltrePatient(" ", "", null))).hasSize(4);
    }

    // ---------------------------------------------------------------- Composition

    @Test
    void unServiceNEstAppeleQuUneFoisEtSeulementSiNecessaire() {
        when(dossiers.dossier("PAT-0001")).thenReturn(Optional.of(new DossierPatient(
                "Demo-A", "Amine", "1958-03-14", "O+", List.of(), List.of())));
        FichePatient fiche = patients.trouver("PAT-0001").orElseThrow();
        verifyNoInteractions(dossiers, portail, telemetrie);

        assertThat(fiche.dossier()).isPresent();
        assertThat(fiche.dossier()).isPresent();

        verify(dossiers, times(1)).dossier("PAT-0001");
        verifyNoInteractions(portail, telemetrie);
    }

    @Test
    void unePanneEstMemoriseePourNePasAttendreDeuxFois() {
        when(portail.coordonnees("PAT-0001"))
                .thenThrow(new ServiceIndisponibleException("portail", null));
        FichePatient fiche = patients.trouver("PAT-0001").orElseThrow();

        assertThatThrownBy(fiche::coordonnees).isInstanceOf(ServiceIndisponibleException.class);
        assertThatThrownBy(fiche::coordonnees).isInstanceOf(ServiceIndisponibleException.class);

        verify(portail, times(1)).coordonnees("PAT-0001");
    }

    @Test
    void leTraitementEnCoursExclutLesPrescriptionsTerminees() {
        LocalDate aujourdhui = LocalDate.now();
        when(portail.prescriptions("PAT-0001")).thenReturn(List.of(
                new Prescription("1", "En cours", "1/j", aujourdhui.plusDays(10)),
                new Prescription("2", "Terminee", "1/j", aujourdhui.minusDays(1)),
                new Prescription("3", "Dernier jour", "1/j", aujourdhui),
                new Prescription("4", "Au long cours", "1/j", null)));

        assertThat(patients.traitementEnCours("PAT-0001")).extracting(Prescription::medicament)
                .containsExactly("En cours", "Dernier jour", "Au long cours");
    }

    @Test
    void lHistoriqueEstTrieEtLimite() {
        when(dossiers.historique("PAT-0001", null)).thenReturn(List.of(
                new Acte("A", "ancien", "2026-01-10"),
                new Acte("C", "recent", "2026-09-15"),
                new Acte("B", "milieu", "2026-05-02")));

        assertThat(patients.historique("PAT-0001", null, 2)).extracting(Acte::code)
                .containsExactly("C", "B");
        assertThatThrownBy(() -> patients.historique("PAT-0001", null, 0))
                .isInstanceOf(RequeteInvalideException.class);
        assertThatThrownBy(() -> patients.alertesRecentes("PAT-0001", 101))
                .isInstanceOf(RequeteInvalideException.class);
    }

    // ---------------------------------------------------------------- Interventions

    @Test
    void uneSeuleFicheResteOuverteParPatient() {
        Intervention premiere = interventions.enregistrer(demande("PAT-0001", "ALERTE-1",
                Gravite.MODEREE, TypeIntervention.RENDEZ_VOUS));
        Intervention seconde = interventions.enregistrer(demande("PAT-0001", "ALERTE-2",
                Gravite.CRITIQUE, TypeIntervention.AMBULANCE));

        assertThat(seconde.getId()).isEqualTo(premiere.getId());
        assertThat(seconde.getAlerteId()).isEqualTo("ALERTE-2");
        assertThat(seconde.getType()).isEqualTo(TypeIntervention.AMBULANCE);
        assertThat(fiches.count()).isEqualTo(1);
    }

    @Test
    void uneFicheIncompleteEstEncoreOuverte() {
        Intervention premiere = interventions.enregistrer(new DemandeIntervention("PAT-0002",
                "ALERTE-1", Gravite.CRITIQUE, TypeIntervention.AMBULANCE,
                StatutCouverture.A_REGULARISER, StatutIntervention.INCOMPLETE, null));
        Intervention seconde = interventions.enregistrer(demande("PAT-0002", "ALERTE-1",
                Gravite.CRITIQUE, TypeIntervention.AMBULANCE));

        assertThat(seconde.getId()).isEqualTo(premiere.getId());
        assertThat(seconde.getStatut()).isEqualTo(StatutIntervention.OUVERTE);
    }

    @Test
    void apresClotureUneNouvelleFicheEstCreee() {
        Intervention premiere = interventions.enregistrer(demande("PAT-0001", "ALERTE-1",
                Gravite.CRITIQUE, TypeIntervention.AMBULANCE));
        interventions.cloturer(premiere.getId());
        Intervention seconde = interventions.enregistrer(demande("PAT-0001", "ALERTE-2",
                Gravite.CRITIQUE, TypeIntervention.AMBULANCE));

        assertThat(seconde.getId()).isNotEqualTo(premiere.getId());
        assertThat(interventions.chercher("PAT-0001", StatutIntervention.CLOTUREE))
                .extracting(Intervention::getId).containsExactly(premiere.getId());
        assertThat(interventions.chercher(null, null)).hasSize(2);
    }

    @Test
    void laClotureEstIdempotenteEtRefuseUneFicheInconnue() {
        Intervention fiche = interventions.enregistrer(demande("PAT-0001", "ALERTE-1",
                Gravite.CRITIQUE, TypeIntervention.AMBULANCE));
        interventions.cloturer(fiche.getId());

        assertThat(interventions.cloturer(fiche.getId()).getStatut())
                .isEqualTo(StatutIntervention.CLOTUREE);
        assertThatThrownBy(() -> interventions.cloturer("inconnue"))
                .isInstanceOf(IntrouvableException.class);
    }

    @Test
    void enregistrerNePermetPasDeCloturer() {
        assertThatThrownBy(() -> interventions.enregistrer(new DemandeIntervention("PAT-0001",
                "ALERTE-1", Gravite.CRITIQUE, TypeIntervention.AMBULANCE,
                StatutCouverture.VALIDEE, StatutIntervention.CLOTUREE, null)))
                .isInstanceOf(RequeteInvalideException.class);
        assertThat(fiches.count()).isZero();
    }

    @Test
    void uneUrgencePourUnPatientNonSuiviEstAcceptee() {
        interventions.enregistrer(demande("PAT-0099", "ALERTE-9", Gravite.CRITIQUE,
                TypeIntervention.AMBULANCE));

        FichePatient fiche = patients.trouver("PAT-0099").orElseThrow();
        assertThat(fiche.getServiceHospitalier())
                .isEqualTo(InterventionService.SERVICE_NON_AFFECTE);
        assertThat(fiche.getNiveauRisque()).isEqualTo(NiveauRisque.ELEVE);
    }

    @Test
    void lesAbonnesRecoiventChaqueMiseAJourJusquAuDesabonnement() {
        List<StatutIntervention> recus = new ArrayList<>();
        Runnable desabonner = interventions.misesAJour().abonner(
                i -> recus.add(i.getStatut()), e -> { }, () -> { });

        Intervention fiche = interventions.enregistrer(demande("PAT-0001", "ALERTE-1",
                Gravite.CRITIQUE, TypeIntervention.AMBULANCE));
        interventions.cloturer(fiche.getId());
        desabonner.run();
        interventions.enregistrer(demande("PAT-0001", "ALERTE-2", Gravite.CRITIQUE,
                TypeIntervention.AMBULANCE));

        assertThat(recus).containsExactly(StatutIntervention.OUVERTE,
                StatutIntervention.CLOTUREE);
    }

    private static DemandeIntervention demande(String patientId, String alerteId,
                                               Gravite gravite, TypeIntervention type) {
        return new DemandeIntervention(patientId, alerteId, gravite, type,
                StatutCouverture.VALIDEE, StatutIntervention.OUVERTE, "REF-1");
    }
}
