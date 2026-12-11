package tn.enicarthage.health.orchestrator.service;

import java.time.Duration;
import java.util.List;

/** Quelques essais rapprochés, puis une tentative régulière tant que la panne dure. */
public record PolitiqueReprise(List<Duration> essaisRapides, Duration reprise) {

    /** Attente après le n-ième échec consécutif (n commence à 1). */
    public Duration delaiApres(int echec) {
        return echec <= essaisRapides.size() ? essaisRapides.get(echec - 1) : reprise;
    }

    public boolean essaisRapidesEpuises(int echecs) {
        return echecs > essaisRapides.size();
    }
}
