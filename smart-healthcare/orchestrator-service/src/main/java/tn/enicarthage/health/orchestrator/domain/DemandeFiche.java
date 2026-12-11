package tn.enicarthage.health.orchestrator.domain;

/** Contenu envoyé à la mutation enregistrerIntervention (type InterventionInput). */
public record DemandeFiche(String patientId, String alerteId, Gravite gravite,
                           TypeIntervention type, StatutCouverture couverture,
                           StatutIntervention statut, String referenceExterne) {
}
