package tn.enicarthage.health.dashboard.client;

import java.util.List;
import java.util.Optional;
import tn.enicarthage.health.dashboard.domain.Coordonnees;
import tn.enicarthage.health.dashboard.domain.Prescription;

public interface PortailClient {
    Optional<Coordonnees> coordonnees(String patientId);

    List<Prescription> prescriptions(String patientId);
}
