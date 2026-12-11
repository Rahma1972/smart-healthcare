package tn.enicarthage.health.orchestrator.client;

import java.time.LocalDate;
import tn.enicarthage.health.orchestrator.domain.Couverture;

public interface DossierClient {

    /**
     * Consulte le dossier certifié puis les droits d'assurance pour l'acte prévu.
     *
     * @throws ServiceIndisponibleException si le service ne répond pas
     */
    Couverture verifierCouverture(String patientId, String codeActe, LocalDate dateSoin);
}
