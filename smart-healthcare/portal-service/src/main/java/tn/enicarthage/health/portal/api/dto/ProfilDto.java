package tn.enicarthage.health.portal.api.dto;

import tn.enicarthage.health.portal.domain.ProfilPatient;
import com.fasterxml.jackson.annotation.JsonRootName;

@JsonRootName("patient")
public record ProfilDto(String id, String nom, String prenom, String telephone, String email,
                        String adresse, String ville, String contactUrgence, Liens liens) {

    public static ProfilDto de(ProfilPatient p) {
        String self = Uris.de(Uris.PATIENTS, p.getId());
        return new ProfilDto(p.getId(), p.getNom(), p.getPrenom(), p.getTelephone(), p.getEmail(),
                p.getAdresse(), p.getVille(), p.getContactUrgence(),
                new Liens(self, null, null, null, self + "/ordonnances",
                        Uris.RENDEZ_VOUS + "?patientId=" + p.getId()));
    }
}
