package tn.enicarthage.health.orchestrator.domain;

/** Alerte telle que la télémétrie la diffuse. */
public record AlerteRecue(String alerteId, String patientId, Gravite gravite, String motif) {
}
