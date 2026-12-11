package tn.enicarthage.health.orchestrator.domain;

public record Fiche(String id, String alerteId, Gravite gravite, TypeIntervention type,
                    StatutCouverture couverture, StatutIntervention statut,
                    String referenceExterne) {
}
