package tn.enicarthage.health.dashboard.domain;

import java.time.LocalDate;

/** dateFin absente : traitement au long cours. */
public record Prescription(String id, String medicament, String posologie, LocalDate dateFin) {
}
