package tn.enicarthage.health.telemetry.service;

/**
 * Bilan du traitement d'une mesure.
 *
 * @param anormale   la mesure dépasse au moins un seuil
 * @param alerteId   alerte créée ou déjà ouverte ; nul si aucune
 */
public record Traitement(boolean anormale, String alerteId) { }
