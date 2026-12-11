package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.DemandeAmbulance;
import tn.enicarthage.health.portal.domain.StatutAmbulance;
import com.fasterxml.jackson.annotation.JsonRootName;
import java.time.LocalDateTime;

@JsonRootName("ambulance")
public record AmbulanceDto(Long id, String patientId, String alerteId, String adresse, String motif,
                           StatutAmbulance statut, LocalDateTime demandeeLe, Liens liens) {

    public static AmbulanceDto de(DemandeAmbulance d) {
        String patientId = d.getPatient().getId();
        return new AmbulanceDto(d.getId(), patientId, d.getAlerteId(), d.getAdresse(), d.getMotif(),
                d.getStatut(), d.getDemandeeLe(),
                new Liens(Uris.de(Uris.AMBULANCES, d.getId()),
                        Uris.de(Uris.PATIENTS, patientId), null, null, null, null));
    }
}
