package tn.enicarthage.health.security;

import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Questions posées sur l'appelant d'une opération. */
public final class Appelant {

    private Appelant() { }

    /** Rôles de l'appelant, sans le préfixe ROLE_ ; vide s'il n'est pas authentifié. */
    public static Set<String> roles(Authentication appelant) {
        if (appelant == null || !appelant.isAuthenticated()) {
            return Set.of();
        }
        return appelant.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .collect(Collectors.toUnmodifiableSet());
    }

    public static boolean aLeRole(Authentication appelant, String role) {
        return roles(appelant).contains(role);
    }

    /**
     * Un patient n'accède qu'à ses propres données. Les autres rôles ne sont pas concernés :
     * leur droit sur l'opération est contrôlé avant, par les règles du service.
     *
     * @throws AccessDeniedException (réponse 403) si le patient vise un autre dossier
     */
    public static void exigerProprietaire(Authentication appelant, String patientId) {
        if (!aLeRole(appelant, Roles.PATIENT)) {
            return;
        }
        String duJeton = appelant.getPrincipal() instanceof Jwt jeton
                ? jeton.getClaimAsString(Revendications.PATIENT_ID) : null;
        if (duJeton == null || !duJeton.equals(patientId)) {
            throw new AccessDeniedException("Un patient n'accède qu'à ses propres données");
        }
    }
}
