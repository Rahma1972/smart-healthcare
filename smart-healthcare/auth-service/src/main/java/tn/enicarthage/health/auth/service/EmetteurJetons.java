package tn.enicarthage.health.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;
import tn.enicarthage.health.auth.domain.Utilisateur;
import tn.enicarthage.health.security.Revendications;

/** Jeton signé en RS256 : utilisateur, rôle, identifiant patient et expiration. */
@Component
public class EmetteurJetons {
    private final JwtEncoder signataire;
    private final Clock horloge;
    private final Duration duree;

    public EmetteurJetons(JwtEncoder signataire, Clock horloge,
                          @Value("${auth.duree-jeton}") Duration duree) {
        this.signataire = signataire;
        this.horloge = horloge;
        this.duree = duree;
    }

    public String emettre(Utilisateur utilisateur) {
        Instant maintenant = horloge.instant();
        JwtClaimsSet.Builder revendications = JwtClaimsSet.builder()
                .issuer("smart-healthcare-auth")
                .subject(utilisateur.getIdentifiant())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(duree))
                .claim(Revendications.ROLE, utilisateur.getRole());
        if (utilisateur.getPatientId() != null) {
            revendications.claim(Revendications.PATIENT_ID, utilisateur.getPatientId());
        }
        return signataire.encode(JwtEncoderParameters.from(
                        JwsHeader.with(SignatureAlgorithm.RS256).build(), revendications.build()))
                .getTokenValue();
    }

    public long dureeEnSecondes() {
        return duree.toSeconds();
    }
}
