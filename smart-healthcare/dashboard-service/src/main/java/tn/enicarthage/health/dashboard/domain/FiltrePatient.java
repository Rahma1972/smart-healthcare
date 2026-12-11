package tn.enicarthage.health.dashboard.domain;

/** Critères combinables ; un critère absent ne filtre rien. */
public record FiltrePatient(String serviceHospitalier, String pathologie,
                            NiveauRisque niveauRisque) {
}
