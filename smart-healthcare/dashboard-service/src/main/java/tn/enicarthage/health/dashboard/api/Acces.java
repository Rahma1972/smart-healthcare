package tn.enicarthage.health.dashboard.api;

public final class Acces {

    public static final String SOIGNANT = "hasAnyRole('MEDECIN', 'INFIRMIER')";

    public static final String MEDECIN = "hasRole('MEDECIN')";

    public static final String LISTE_PATIENTS = "hasAnyRole('MEDECIN', 'ADMINISTRATEUR')";

    public static final String IDENTITE =
            "hasAnyRole('MEDECIN', 'INFIRMIER', 'ADMINISTRATEUR')";

    public static final String INTERVENTIONS =
            "hasAnyRole('MEDECIN', 'INFIRMIER', 'SERVICE')";
    public static final String PROCESSUS = "hasRole('SERVICE')";

    private Acces() { }
}
