package tn.enicarthage.health.dashboard.domain;

public record Alerte(String id, String patientId, Gravite gravite, String motif,
                     Constante mesure) {
}
