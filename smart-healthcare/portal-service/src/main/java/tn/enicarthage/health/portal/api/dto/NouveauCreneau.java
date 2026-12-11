package tn.enicarthage.health.portal.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDateTime;

public record NouveauCreneau(
        @NotNull @Pattern(regexp = "MED-[0-9]{4}") String medecinId,
        @NotNull LocalDateTime debut,
        @NotNull @Min(5) @Max(120) Integer dureeMinutes) {
}
