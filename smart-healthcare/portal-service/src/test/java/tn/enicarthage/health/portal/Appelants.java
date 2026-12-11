package tn.enicarthage.health.portal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Appelants simulés pour les tests : un jeton déjà vérifié, avec son rôle. */
final class Appelants {

    private Appelants() { }

    static RequestPostProcessor patient(String patientId) {
        return jwt().jwt(j -> j.claim("patientId", patientId))
                .authorities(new SimpleGrantedAuthority("ROLE_PATIENT"));
    }

    static RequestPostProcessor medecin() {
        return role("MEDECIN");
    }

    static RequestPostProcessor infirmier() {
        return role("INFIRMIER");
    }

    static RequestPostProcessor admin() {
        return role("ADMINISTRATEUR");
    }

    static RequestPostProcessor service() {
        return role("SERVICE");
    }

    private static RequestPostProcessor role(String nom) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + nom));
    }
}
