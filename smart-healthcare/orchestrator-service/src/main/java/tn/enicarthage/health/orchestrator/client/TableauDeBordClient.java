package tn.enicarthage.health.orchestrator.client;

import java.util.List;
import tn.enicarthage.health.orchestrator.domain.DemandeFiche;
import tn.enicarthage.health.orchestrator.domain.Fiche;

public interface TableauDeBordClient {

    List<Fiche> fiches(String patientId);

    Fiche enregistrer(DemandeFiche demande);
}
