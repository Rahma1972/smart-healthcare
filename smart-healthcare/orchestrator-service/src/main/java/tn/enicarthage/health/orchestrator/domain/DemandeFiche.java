package tn.enicarthage.health.orchestrator.domain;

public record DemandeFiche(String patientId, String alerteId, Gravite gravite,
                           TypeIntervention type, StatutCouverture couverture,
                           StatutIntervention statut, String referenceExterne) {
}
