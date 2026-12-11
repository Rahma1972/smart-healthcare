package tn.enicarthage.health.portal.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NouvelleAmbulance(
        @NotNull @Pattern(regexp = "PAT-[0-9]{4}") String patientId,
        @NotBlank @Size(max = 64) String alerteId,
        @Size(max = 200) String adresse,
        @NotBlank @Size(max = 200) String motif) {
}
