package tn.enicarthage.health.auth.api;

import com.fasterxml.jackson.annotation.JsonInclude;

/** @param expireDans durée de validité du jeton, en secondes */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReponseConnexion(String jeton, String type, long expireDans, String role,
                               String patientId) {
}
