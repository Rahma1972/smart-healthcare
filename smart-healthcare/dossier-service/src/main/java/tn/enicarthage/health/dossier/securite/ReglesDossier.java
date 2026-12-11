package tn.enicarthage.health.dossier.securite;

import static tn.enicarthage.health.security.Roles.ADMINISTRATEUR;
import static tn.enicarthage.health.security.Roles.MEDECIN;
import static tn.enicarthage.health.security.Roles.SERVICE;

import java.util.Map;
import java.util.Set;

/**
 * Rôles admis pour chaque opération du WSDL (conception, section 10). Une opération absente
 * de cette table est refusée à tout le monde.
 */
public final class ReglesDossier {
    private static final Map<String, Set<String>> ROLES_PAR_OPERATION = Map.of(
            "consulterDossier", Set.of(MEDECIN, SERVICE),
            "consulterHistorique", Set.of(MEDECIN, SERVICE),
            "verifierDroitsCNAM", Set.of(ADMINISTRATEUR, SERVICE),
            "emettreFeuilleDeSoins", Set.of(ADMINISTRATEUR),
            "comparerGaranties", Set.of(ADMINISTRATEUR));

    private ReglesDossier() { }

    public static boolean autorise(String operation, Set<String> roles) {
        Set<String> admis = operation == null ? null : ROLES_PAR_OPERATION.get(operation);
        return admis != null && roles.stream().anyMatch(admis::contains);
    }
}
