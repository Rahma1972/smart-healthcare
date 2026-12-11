package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.Medecin;
import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName("medecin")
public record MedecinDto(String id, String nom, String specialite, Liens liens) {

    public static MedecinDto de(Medecin m) {
        return new MedecinDto(m.getId(), m.getNom(), m.getSpecialite(),
                Liens.vers(Uris.de(Uris.MEDECINS, m.getId())));
    }
}
