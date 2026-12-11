package tn.enicarthage.health.portal.api.dto;

/** URI des ressources (règle RESTful n° 1). Relatives pour rester valables derrière la Gateway. */
public final class Uris {
    public static final String BASE = "/api/portal";
    public static final String MEDECINS = BASE + "/medecins";
    public static final String CRENEAUX = BASE + "/creneaux";
    public static final String RENDEZ_VOUS = BASE + "/rendez-vous";
    public static final String PATIENTS = BASE + "/patients";
    public static final String AMBULANCES = BASE + "/ambulances";

    private Uris() { }

    public static String de(String collection, Object id) {
        return collection + "/" + id;
    }
}
