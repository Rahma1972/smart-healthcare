package tn.enicarthage.health.orchestrator.domain;

public enum StatutProcessus {
    EN_COURS,
    /** Un service n'a pas répondu : nouvelle tentative à la date prévue. */
    EN_ATTENTE,
    TERMINE,
    /** Le portail refuse la demande : la fiche reste INCOMPLETE pour le personnel. */
    ACTION_MANUELLE
}
