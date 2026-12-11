package tn.enicarthage.health.portal.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** PATCH : seuls les champs envoyés sont modifiés. Le nom relève du dossier certifié. */
public record ModificationProfil(
        @Pattern(regexp = "\\+?[0-9 ]{8,20}") String telephone,
        @Email @Size(min = 3, max = 120) String email,
        @Size(min = 1, max = 200) String adresse,
        @Size(min = 1, max = 80) String ville,
        @Size(min = 1, max = 120) String contactUrgence) {
}
