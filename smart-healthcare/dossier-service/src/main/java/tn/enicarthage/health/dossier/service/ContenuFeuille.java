package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.PriseEnCharge;
import java.time.LocalDate;
import java.util.List;

public record ContenuFeuille(String numero, String patientId, String matriculeCnam, String codeVignette,
                             String medecinId, LocalDate dateSoin, PriseEnCharge priseEnCharge,
                             List<LigneActe> lignes, Totaux totaux) {
}
