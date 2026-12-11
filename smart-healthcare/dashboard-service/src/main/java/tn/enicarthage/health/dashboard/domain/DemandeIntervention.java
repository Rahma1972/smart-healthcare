package tn.enicarthage.health.dashboard.domain;

/** Contenu d'une fiche d'intervention, tel que l'orchestrateur l'envoie. */
public record DemandeIntervention(String patientId, String alerteId, Gravite gravite,
                                  TypeIntervention type, StatutCouverture couverture,
                                  StatutIntervention statut, String referenceExterne) {
}
