package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.ActeCatalogue;
import tn.enicarthage.health.dossier.domain.PriseEnCharge;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calculs en dinars, arrondis au millime. */
public final class CalculFeuille {
    private CalculFeuille() { }

    public static LigneActe calculer(ActeCatalogue acte, int coefficient, PriseEnCharge priseEnCharge) {
        BigDecimal montant = acte.lettreCle().tarif()
                .multiply(BigDecimal.valueOf(coefficient))
                .setScale(3, RoundingMode.HALF_UP);
        Integer taux = priseEnCharge == null
                ? null : BaremeRemboursement.taux(priseEnCharge, acte.categorie());
        BigDecimal part = taux == null
                ? BigDecimal.ZERO.setScale(3)
                : montant.multiply(BigDecimal.valueOf(taux))
                         .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP);
        return new LigneActe(acte, coefficient, taux, montant, part);
    }

    public static Totaux totaliser(List<LigneActe> lignes) {
        BigDecimal total = BigDecimal.ZERO.setScale(3);
        BigDecimal part = BigDecimal.ZERO.setScale(3);
        for (LigneActe ligne : lignes) {
            total = total.add(ligne.montant());
            part = part.add(ligne.partCnam());
        }
        return new Totaux(total, part, total.subtract(part));
    }
}
