package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.Creneau;
import com.fasterxml.jackson.annotation.JsonRootName;
import java.time.LocalDateTime;

@JsonRootName("creneau")
public record CreneauDto(Long id, String medecinId, LocalDateTime debut, int dureeMinutes,
                         boolean disponible, Liens liens) {

    public static CreneauDto de(Creneau c) {
        String medecinId = c.getMedecin().getId();
        return new CreneauDto(c.getId(), medecinId, c.getDebut(), c.getDureeMinutes(),
                c.isDisponible(),
                new Liens(Uris.de(Uris.CRENEAUX, c.getId()), null,
                        Uris.de(Uris.MEDECINS, medecinId), null, null, null));
    }
}
