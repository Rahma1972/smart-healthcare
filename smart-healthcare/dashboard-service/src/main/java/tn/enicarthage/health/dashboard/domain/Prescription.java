package tn.enicarthage.health.dashboard.domain;

import java.time.LocalDate;

public record Prescription(String id, String medicament, String posologie, LocalDate dateFin) {
}
