package tn.enicarthage.health.dashboard.api;

/**
 * Expressions de rôle des annotations {@code @PreAuthorize} (conception, section 10).
 * Le contrôle porte sur le jeton de l'utilisateur ; les appels vers les autres services
 * utilisent ensuite le jeton de rôle SERVICE du tableau de bord.
 */
public final class Acces {
    /** Fiche d'un patient, constantes et alertes. */
    public static final String SOIGNANT = "hasAnyRole('MEDECIN', 'INFIRMIER')";
    /** Dossier certifié, historique, coordonnées, traitement, clôture. */
    public static final String MEDECIN = "hasRole('MEDECIN')";
    /** Liste filtrée des patients. */
    public static final String LISTE_PATIENTS = "hasAnyRole('MEDECIN', 'ADMINISTRATEUR')";
    /** Nom et prénom : tous ceux qui peuvent atteindre un patient. */
    public static final String IDENTITE =
            "hasAnyRole('MEDECIN', 'INFIRMIER', 'ADMINISTRATEUR')";
    /** Lecture des interventions, aussi par le processus. */
    public static final String INTERVENTIONS =
            "hasAnyRole('MEDECIN', 'INFIRMIER', 'SERVICE')";
    /** Publication d'une fiche : le processus seulement. */
    public static final String PROCESSUS = "hasRole('SERVICE')";

    private Acces() { }
}
