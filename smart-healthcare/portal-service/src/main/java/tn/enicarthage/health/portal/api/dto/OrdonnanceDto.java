package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.Ordonnance;
import com.fasterxml.jackson.annotation.JsonRootName;
import java.time.LocalDate;
import java.util.List;

@JsonRootName("ordonnance")
public record OrdonnanceDto(Long id, String patientId, String medecinId, LocalDate dateEmission,
                            List<PrescriptionDto> prescriptions, Liens liens) {

    public static OrdonnanceDto de(Ordonnance o) {
        String patientId = o.getPatient().getId();
        String medecinId = o.getMedecin().getId();
        return new OrdonnanceDto(o.getId(), patientId, medecinId, o.getDateEmission(),
                o.getPrescriptions().stream().map(PrescriptionDto::de).toList(),
                new Liens(Uris.de(Uris.PATIENTS, patientId) + "/ordonnances",
                        Uris.de(Uris.PATIENTS, patientId),
                        Uris.de(Uris.MEDECINS, medecinId), null, null, null));
    }
}
