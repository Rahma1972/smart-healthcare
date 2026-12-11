package tn.enicarthage.health.orchestrator.client;

import java.time.LocalDate;
import tn.enicarthage.health.orchestrator.domain.Couverture;

public interface DossierClient {

    Couverture verifierCouverture(String patientId, String codeActe, LocalDate dateSoin);
}
