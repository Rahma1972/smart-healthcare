package tn.enicarthage.health.dashboard.client;

import java.util.List;
import java.util.Optional;
import tn.enicarthage.health.dashboard.domain.Acte;
import tn.enicarthage.health.dashboard.domain.DossierPatient;

public interface DossierClient {
    Optional<DossierPatient> dossier(String patientId);

    List<Acte> historique(String patientId, String depuis);
}
