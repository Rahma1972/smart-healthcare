package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.Prescription;
import java.time.LocalDate;

public record PrescriptionDto(Long id, String medicament, String posologie, LocalDate dateFin) {

    public static PrescriptionDto de(Prescription p) {
        return new PrescriptionDto(p.getId(), p.getMedicament(), p.getPosologie(), p.getDateFin());
    }
}
