package tn.enicarthage.health.dashboard.client;

import java.util.List;
import java.util.Optional;
import tn.enicarthage.health.dashboard.domain.Alerte;
import tn.enicarthage.health.dashboard.domain.Constante;

public interface TelemetrieClient {
    Optional<Constante> dernieresConstantes(String patientId);

    List<Alerte> alertesRecentes(String patientId, int limite);

    Source<Alerte> alertes();

    Source<Constante> constantes(String patientId);
}
