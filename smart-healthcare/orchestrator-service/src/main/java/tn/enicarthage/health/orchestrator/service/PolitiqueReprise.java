package tn.enicarthage.health.orchestrator.service;

import java.time.Duration;
import java.util.List;

public record PolitiqueReprise(List<Duration> essaisRapides, Duration reprise) {

    public Duration delaiApres(int echec) {
        return echec <= essaisRapides.size() ? essaisRapides.get(echec - 1) : reprise;
    }

    public boolean essaisRapidesEpuises(int echecs) {
        return echecs > essaisRapides.size();
    }
}
