package tn.enicarthage.health.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Identifiants(
        @NotBlank @Size(max = 50) String identifiant,
        @NotBlank @Size(max = 72) String motDePasse) {

    @Override
    public String toString() {
        return "Identifiants[identifiant=" + identifiant + "]";
    }
}
