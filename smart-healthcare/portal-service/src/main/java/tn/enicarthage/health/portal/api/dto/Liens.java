package tn.enicarthage.health.portal.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record Liens(String self, String patient, String medecin, String creneau,
                    String ordonnances, String rendezVous) {

    public static Liens vers(String self) {
        return new Liens(self, null, null, null, null, null);
    }
}
