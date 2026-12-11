package tn.enicarthage.health.dashboard.client;

import java.util.List;
import java.util.Optional;
import tn.enicarthage.health.dashboard.domain.Acte;
import tn.enicarthage.health.dashboard.domain.DossierPatient;

/** Lecture du dossier certifié (SOAP). Résultat vide si le patient y est inconnu. */
public interface DossierClient {
    Optional<DossierPatient> dossier(String patientId);

    /** depuis : date AAAA-MM-JJ, facultative. */
    List<Acte> historique(String patientId, String depuis);
}
