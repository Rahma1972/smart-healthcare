package tn.enicarthage.health.orchestrator.client;

import java.util.List;
import tn.enicarthage.health.orchestrator.domain.DemandeFiche;
import tn.enicarthage.health.orchestrator.domain.Fiche;

public interface TableauDeBordClient {

    /** Toutes les fiches du patient, clôturées comprises. */
    List<Fiche> fiches(String patientId);

    /** Crée la fiche, ou met à jour la fiche ouverte du patient. */
    Fiche enregistrer(DemandeFiche demande);
}
