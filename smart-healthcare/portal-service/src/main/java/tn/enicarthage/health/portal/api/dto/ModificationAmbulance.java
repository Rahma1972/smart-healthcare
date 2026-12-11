package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.StatutAmbulance;
import jakarta.validation.constraints.NotNull;

public record ModificationAmbulance(@NotNull StatutAmbulance statut) {
}
