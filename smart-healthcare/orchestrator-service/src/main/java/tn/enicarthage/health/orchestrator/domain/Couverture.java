package tn.enicarthage.health.orchestrator.domain;

public record Couverture(StatutCouverture statut, String motif) {

    public static Couverture validee(String motif) {
        return new Couverture(StatutCouverture.VALIDEE, motif);
    }

    public static Couverture aRegulariser(String motif) {
        return new Couverture(StatutCouverture.A_REGULARISER, motif);
    }
}
