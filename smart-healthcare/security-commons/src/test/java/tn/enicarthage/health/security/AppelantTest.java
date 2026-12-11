package tn.enicarthage.health.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

/** Le convertisseur de jeton et la règle « un patient ne voit que ses données ». */
class AppelantTest {

    @Test
    void leRoleDuJetonDevientUneAutorite() {
        Authentication medecin = appelant("MEDECIN", null);
        assertThat(Appelant.roles(medecin)).containsExactly("MEDECIN");
        assertThat(medecin.getName()).isEqualTo("compte");
    }

    @Test
    void unPatientAccedeASesDonneesSeulement() {
        Authentication patient = appelant("PATIENT", "PAT-0001");
        Appelant.exigerProprietaire(patient, "PAT-0001");
        assertThatThrownBy(() -> Appelant.exigerProprietaire(patient, "PAT-0002"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unPatientSansIdentifiantNAccedeARien() {
        Authentication patient = appelant("PATIENT", null);
        assertThatThrownBy(() -> Appelant.exigerProprietaire(patient, "PAT-0001"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void lesAutresRolesNeSontPasLimitesAUnDossier() {
        Appelant.exigerProprietaire(appelant("MEDECIN", null), "PAT-0002");
        Appelant.exigerProprietaire(appelant("SERVICE", null), "PAT-0002");
    }

    private static Authentication appelant(String role, String patientId) {
        Jwt.Builder jeton = Jwt.withTokenValue("jeton").header("alg", "RS256")
                .subject("compte").claim("role", role).claims(c -> {
                    if (patientId != null) {
                        c.put("patientId", patientId);
                    }
                });
        return Jetons.convertisseur().convert(jeton.build());
    }
}
