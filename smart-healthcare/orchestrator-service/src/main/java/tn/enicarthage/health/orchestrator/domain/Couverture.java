package tn.enicarthage.health.orchestrator.domain;

/** Résultat de la vérification d'assurance. */
public record Couverture(StatutCouverture statut, String motif) {

    public static Couverture validee(String motif) {
        return new Couverture(StatutCouverture.VALIDEE, motif);
    }

    public static Couverture aRegulariser(String motif) {
        return new Couverture(StatutCouverture.A_REGULARISER, motif);
    }
}
