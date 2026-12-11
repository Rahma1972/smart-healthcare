package tn.enicarthage.health.orchestrator.domain;

/** Fiche d'intervention lue sur le tableau de bord. */
public record Fiche(String id, String alerteId, Gravite gravite, TypeIntervention type,
                    StatutCouverture couverture, StatutIntervention statut,
                    String referenceExterne) {
}
