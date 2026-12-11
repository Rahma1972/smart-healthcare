package tn.enicarthage.health.auth.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.enicarthage.health.auth.domain.Utilisateur;
import tn.enicarthage.health.auth.repository.UtilisateurRepository;
import tn.enicarthage.health.security.Roles;

/**
 * Comptes de démonstration, un par rôle, plus un compte par service appelant. Ils sont
 * réécrits à chaque démarrage : la configuration fait foi pour les mots de passe.
 */
@Configuration
public class Comptes {

    @Bean
    CommandLineRunner creerLesComptes(UtilisateurRepository comptes, PasswordEncoder hachage,
                                      Environment configuration) {
        return args -> {
            creer(comptes, hachage, configuration, "patient", Roles.PATIENT, "PAT-0001");
            creer(comptes, hachage, configuration, "medecin", Roles.MEDECIN, null);
            creer(comptes, hachage, configuration, "infirmier", Roles.INFIRMIER, null);
            creer(comptes, hachage, configuration, "admin", Roles.ADMINISTRATEUR, null);
            creer(comptes, hachage, configuration, "orchestrateur", Roles.SERVICE, null);
            creer(comptes, hachage, configuration, "tableau-de-bord", Roles.SERVICE, null);
        };
    }

    private static void creer(UtilisateurRepository comptes, PasswordEncoder hachage,
                              Environment configuration, String identifiant, String role,
                              String patientId) {
        String motDePasse = configuration.getRequiredProperty(
                "auth.mots-de-passe." + identifiant);
        if (motDePasse.isBlank()) {
            throw new IllegalStateException("Mot de passe vide pour le compte " + identifiant);
        }
        comptes.save(new Utilisateur(identifiant, hachage.encode(motDePasse), role, patientId));
    }
}
