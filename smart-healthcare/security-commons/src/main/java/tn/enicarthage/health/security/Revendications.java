package tn.enicarthage.health.security;

/** Noms des revendications (claims) portées par le jeton, en plus de sub, iat et exp. */
public final class Revendications {
    public static final String ROLE = "role";
    /** Présente seulement pour un compte de rôle PATIENT. */
    public static final String PATIENT_ID = "patientId";

    private Revendications() { }
}
