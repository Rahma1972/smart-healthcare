package tn.enicarthage.health.portal.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ModificationRendezVous(@NotNull Long creneauId, @Size(max = 200) String motif) {
}
