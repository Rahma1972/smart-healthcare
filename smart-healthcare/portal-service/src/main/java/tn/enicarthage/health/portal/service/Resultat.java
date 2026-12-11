package tn.enicarthage.health.portal.service;

/** Distingue une création (201) d'une demande déjà traitée pour la même alerte (200). */
public record Resultat<T>(T ressource, boolean cree) {
}
