package tn.enicarthage.health.security;

/** Les cinq rôles de la conception (section 10). Le jeton en porte un seul. */
public final class Roles {
    public static final String PATIENT = "PATIENT";
    public static final String MEDECIN = "MEDECIN";
    public static final String INFIRMIER = "INFIRMIER";
    public static final String ADMINISTRATEUR = "ADMINISTRATEUR";
    /** Rôle interne : appels de l'orchestrateur et du tableau de bord. */
    public static final String SERVICE = "SERVICE";

    private Roles() { }
}
