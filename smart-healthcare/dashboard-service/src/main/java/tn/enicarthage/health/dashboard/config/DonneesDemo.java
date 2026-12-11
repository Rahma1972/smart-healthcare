package tn.enicarthage.health.dashboard.config;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.enicarthage.health.dashboard.domain.DemandeIntervention;
import tn.enicarthage.health.dashboard.domain.Gravite;
import tn.enicarthage.health.dashboard.domain.Intervention;
import tn.enicarthage.health.dashboard.domain.NiveauRisque;
import tn.enicarthage.health.dashboard.domain.StatutCouverture;
import tn.enicarthage.health.dashboard.domain.StatutIntervention;
import tn.enicarthage.health.dashboard.domain.SuiviClinique;
import tn.enicarthage.health.dashboard.domain.TypeIntervention;
import tn.enicarthage.health.dashboard.repository.InterventionRepository;
import tn.enicarthage.health.dashboard.repository.SuiviCliniqueRepository;

/** Données entièrement fictives, mêmes identifiants patients que les autres services. */
@Configuration
public class DonneesDemo {

    @Bean
    CommandLineRunner initialiser(SuiviCliniqueRepository suivis) {
        return args -> {
            if (suivis.count() > 0) {
                return;
            }
            suivis.saveAll(List.of(
                    new SuiviClinique("PAT-0001", "Cardiologie", "Hypertension",
                            NiveauRisque.ELEVE),
                    new SuiviClinique("PAT-0002", "Pneumologie", "Asthme", NiveauRisque.MODERE),
                    new SuiviClinique("PAT-0003", "Médecine générale", null, NiveauRisque.FAIBLE),
                    new SuiviClinique("PAT-0004", "Endocrinologie", "Diabète de type 2",
                            NiveauRisque.MODERE)));
        };
    }

    /**
     * Fiches d'intervention déjà présentes au premier démarrage, pour que la liste du médecin
     * ne soit pas vide. Désactivable par {@code dashboard.demo.interventions=false} (tests).
     */
    @Bean
    @ConditionalOnProperty(name = "dashboard.demo.interventions", havingValue = "true",
            matchIfMissing = true)
    CommandLineRunner initialiserInterventions(InterventionRepository interventions) {
        return args -> {
            Instant maintenant = Instant.now();
            // Chaque fiche n'est créée qu'une fois, et une fiche ouverte seulement si le patient
            // n'en a pas déjà une (une seule fiche ouverte par patient)
            creerSiAbsente(interventions, fiche("DEMO-FICHE-0002", "PAT-0002", "DEMO-ALERTE-0002",
                    Gravite.MODEREE, TypeIntervention.RENDEZ_VOUS, StatutCouverture.VALIDEE,
                    "demo-rdv-2", maintenant.minus(Duration.ofHours(2))), null);
            creerSiAbsente(interventions, fiche("DEMO-FICHE-0004", "PAT-0004", "DEMO-ALERTE-0004",
                    Gravite.MODEREE, TypeIntervention.RENDEZ_VOUS, StatutCouverture.A_REGULARISER,
                    "demo-rdv-4", maintenant.minus(Duration.ofMinutes(45))), null);
            // Deux fiches clôturées (historique)
            creerSiAbsente(interventions, fiche("DEMO-FICHE-0003", "PAT-0003", "DEMO-ALERTE-0003",
                    Gravite.CRITIQUE, TypeIntervention.AMBULANCE, StatutCouverture.VALIDEE,
                    "demo-amb-3", maintenant.minus(Duration.ofDays(3))),
                    maintenant.minus(Duration.ofDays(3)).plus(Duration.ofHours(2)));
            creerSiAbsente(interventions, fiche("DEMO-FICHE-0001", "PAT-0001", "DEMO-ALERTE-0001",
                    Gravite.CRITIQUE, TypeIntervention.AMBULANCE, StatutCouverture.VALIDEE,
                    "demo-amb-1", maintenant.minus(Duration.ofDays(5))),
                    maintenant.minus(Duration.ofDays(5)).plus(Duration.ofHours(1)));
        };
    }

    /** {@code clotureLe} non nul : la fiche est enregistrée clôturée à cette date. */
    private static void creerSiAbsente(InterventionRepository interventions, Intervention fiche,
                                       Instant clotureLe) {
        if (interventions.existsById(fiche.getId())) {
            return;
        }
        if (clotureLe != null) {
            fiche.cloturer(clotureLe);
        } else if (interventions.findFirstByPatientIdAndStatutNot(
                fiche.getPatientId(), StatutIntervention.CLOTUREE).isPresent()) {
            return;
        }
        interventions.save(fiche);
    }

    private static Intervention fiche(String id, String patientId, String alerteId, Gravite gravite,
                                      TypeIntervention type, StatutCouverture couverture,
                                      String reference, Instant creeeLe) {
        return new Intervention(id, new DemandeIntervention(patientId, alerteId, gravite, type,
                couverture, StatutIntervention.OUVERTE, reference), creeeLe);
    }
}
