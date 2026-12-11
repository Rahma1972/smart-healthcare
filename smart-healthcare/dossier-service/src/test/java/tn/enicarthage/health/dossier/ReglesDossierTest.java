package tn.enicarthage.health.dossier;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tn.enicarthage.health.dossier.securite.ReglesDossier;

/** La table des rôles, comparée ligne à ligne à celle de la conception. */
class ReglesDossierTest {

    private static final List<String> ROLES =
            List.of("PATIENT", "MEDECIN", "INFIRMIER", "ADMINISTRATEUR", "SERVICE");

    @Test
    void consultationDuDossierEtDeLHistorique() {
        assertThat(admis("consulterDossier")).containsExactly("MEDECIN", "SERVICE");
        assertThat(admis("consulterHistorique")).containsExactly("MEDECIN", "SERVICE");
    }

    @Test
    void droitsFeuillesDeSoinsEtGaranties() {
        assertThat(admis("verifierDroitsCNAM")).containsExactly("ADMINISTRATEUR", "SERVICE");
        assertThat(admis("emettreFeuilleDeSoins")).containsExactly("ADMINISTRATEUR");
        assertThat(admis("comparerGaranties")).containsExactly("ADMINISTRATEUR");
    }

    @Test
    void uneOperationInconnueEstRefusee() {
        assertThat(admis("supprimerDossier")).isEmpty();
        assertThat(admis(null)).isEmpty();
    }

    @Test
    void unAppelantSansRoleEstRefuse() {
        assertThat(ReglesDossier.autorise("consulterDossier", Set.of())).isFalse();
    }

    private static List<String> admis(String operation) {
        return ROLES.stream()
                .filter(role -> ReglesDossier.autorise(operation, Set.of(role)))
                .toList();
    }
}
