package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.PriseEnCharge;

public record Comparaison(LigneActe optionA, PriseEnCharge priseEnChargeA,
                          LigneActe optionB, PriseEnCharge priseEnChargeB) {
}
