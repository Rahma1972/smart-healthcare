package tn.enicarthage.health.portal.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** creneauId est facultatif uniquement pour une urgence (alerteId renseigné). */
public record NouveauRendezVous(
        @NotNull @Pattern(regexp = "PAT-[0-9]{4}") String patientId,
        Long creneauId,
        @Size(max = 200) String motif,
        @Size(min = 1, max = 64) String alerteId) {
}
