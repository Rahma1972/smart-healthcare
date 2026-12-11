package tn.enicarthage.health.orchestrator.domain;

public record AlerteRecue(String alerteId, String patientId, Gravite gravite, String motif) {
}
