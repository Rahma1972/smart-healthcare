package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.CategorieActe;
import tn.enicarthage.health.dossier.domain.PriseEnCharge;

public final class BaremeRemboursement {
    private BaremeRemboursement() { }

    public static int taux(PriseEnCharge priseEnCharge, CategorieActe categorie) {
        return switch (priseEnCharge) {
            case PUBLIQUE -> 80;
            case PRIVEE -> switch (categorie) {
                case CONSULTATION, URGENCE, CHIRURGIE -> 80;
                case BIOLOGIE, EXPLORATION -> 50;
            };
            case REMBOURSEMENT -> categorie == CategorieActe.URGENCE ? 80 : 50;
        };
    }
}
