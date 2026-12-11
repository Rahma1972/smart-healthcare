package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.ActeCatalogue;
import java.math.BigDecimal;

/** Une ligne calculée. Le taux est null quand aucun droit n'est ouvert. */
public record LigneActe(ActeCatalogue acte, int coefficient, Integer taux,
                        BigDecimal montant, BigDecimal partCnam) {
}
