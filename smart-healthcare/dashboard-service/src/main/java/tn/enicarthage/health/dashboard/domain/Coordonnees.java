package tn.enicarthage.health.dashboard.domain;

/** Coordonnées tenues à jour par le patient (service REST). */
public record Coordonnees(String telephone, String adresse, String ville, String contactUrgence) {
}
