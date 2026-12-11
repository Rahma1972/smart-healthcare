package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.Creneau;
import tn.enicarthage.health.portal.domain.RendezVous;
import com.fasterxml.jackson.annotation.JsonRootName;
import java.time.LocalDateTime;

@JsonRootName("rendezVous")
public record RendezVousDto(Long id, String patientId, Long creneauId, String medecinId,
                            LocalDateTime debut, String motif, boolean urgence, String alerteId,
                            Liens liens) {

    public static RendezVousDto de(RendezVous r) {
        Creneau c = r.getCreneau();
        String patientId = r.getPatient().getId();
        String medecinId = c.getMedecin().getId();
        return new RendezVousDto(r.getId(), patientId, c.getId(), medecinId, c.getDebut(),
                r.getMotif(), r.estUrgent(), r.getAlerteId(),
                new Liens(Uris.de(Uris.RENDEZ_VOUS, r.getId()),
                        Uris.de(Uris.PATIENTS, patientId),
                        Uris.de(Uris.MEDECINS, medecinId),
                        Uris.de(Uris.CRENEAUX, c.getId()), null, null));
    }
}
