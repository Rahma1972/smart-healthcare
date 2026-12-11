package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.ActeCatalogue;
import java.math.BigDecimal;

public record LigneActe(ActeCatalogue acte, int coefficient, Integer taux,
                        BigDecimal montant, BigDecimal partCnam) {
}
