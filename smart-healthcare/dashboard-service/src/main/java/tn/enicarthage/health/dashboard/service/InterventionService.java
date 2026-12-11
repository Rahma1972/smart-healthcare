package tn.enicarthage.health.dashboard.service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import tn.enicarthage.health.dashboard.client.Source;
import tn.enicarthage.health.dashboard.domain.DemandeIntervention;
import tn.enicarthage.health.dashboard.domain.Gravite;
import tn.enicarthage.health.dashboard.domain.Intervention;
import tn.enicarthage.health.dashboard.domain.NiveauRisque;
import tn.enicarthage.health.dashboard.domain.RequeteInvalideException;
import tn.enicarthage.health.dashboard.domain.StatutIntervention;
import tn.enicarthage.health.dashboard.domain.SuiviClinique;
import tn.enicarthage.health.dashboard.repository.InterventionRepository;
import tn.enicarthage.health.dashboard.repository.SuiviCliniqueRepository;

/**
 * Fiches d'intervention. Règle : une seule fiche ouverte par patient. Les écritures sont
 * sérialisées (une seule instance du service) pour que cette règle tienne.
 */
@Service
public class InterventionService {
    public static final String SERVICE_NON_AFFECTE = "Non affecté";

    private final InterventionRepository interventions;
    private final SuiviCliniqueRepository suivis;
    private final Clock horloge;
    private final Diffuseur<Intervention> misesAJour = new Diffuseur<>();

    public InterventionService(InterventionRepository interventions,
                               SuiviCliniqueRepository suivis, Clock horloge) {
        this.interventions = interventions;
        this.suivis = suivis;
        this.horloge = horloge;
    }

    /** Crée la fiche, ou met à jour la fiche ouverte du patient. */
    public synchronized Intervention enregistrer(DemandeIntervention demande) {
        exiger(demande.patientId(), "patientId");
        exiger(demande.alerteId(), "alerteId");
        if (demande.statut() == StatutIntervention.CLOTUREE) {
            throw new RequeteInvalideException("Utiliser cloturerIntervention pour clôturer");
        }
        suivre(demande.patientId(), demande.gravite());
        Intervention fiche = interventions
                .findFirstByPatientIdAndStatutNot(demande.patientId(), StatutIntervention.CLOTUREE)
                .map(ouverte -> {
                    ouverte.appliquer(demande, horloge.instant());
                    return ouverte;
                })
                .orElseGet(() -> new Intervention(UUID.randomUUID().toString(), demande,
                        horloge.instant()));
        return publier(interventions.save(fiche));
    }

    /** Sans effet si la fiche est déjà clôturée. */
    public synchronized Intervention cloturer(String id) {
        Intervention fiche = interventions.findById(id).orElseThrow(
                () -> new IntrouvableException("Intervention inconnue : " + id));
        if (fiche.getStatut() == StatutIntervention.CLOTUREE) {
            return fiche;
        }
        fiche.cloturer(horloge.instant());
        return publier(interventions.save(fiche));
    }

    /** De la plus récemment modifiée à la plus ancienne. */
    public List<Intervention> chercher(String patientId, StatutIntervention statut) {
        return interventions.findAll(Example.of(Intervention.modele(patientId, statut)),
                Sort.by(Sort.Direction.DESC, "modifieeLe"));
    }

    public Source<Intervention> misesAJour() {
        return misesAJour;
    }

    /** Une urgence n'est jamais refusée : un patient pas encore suivi est ajouté. */
    private void suivre(String patientId, Gravite gravite) {
        if (suivis.findById(patientId).isEmpty()) {
            suivis.save(new SuiviClinique(patientId, SERVICE_NON_AFFECTE, null,
                    gravite == Gravite.CRITIQUE ? NiveauRisque.ELEVE : NiveauRisque.MODERE));
        }
    }

    private Intervention publier(Intervention fiche) {
        misesAJour.publier(fiche);
        return fiche;
    }

    private static void exiger(String valeur, String nom) {
        if (valeur == null || valeur.isBlank()) {
            throw new RequeteInvalideException(nom + " est obligatoire");
        }
    }
}
