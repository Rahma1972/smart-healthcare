package tn.enicarthage.health.dashboard.domain;

public record DemandeIntervention(String patientId, String alerteId, Gravite gravite,
                                  TypeIntervention type, StatutCouverture couverture,
                                  StatutIntervention statut, String referenceExterne) {
}
