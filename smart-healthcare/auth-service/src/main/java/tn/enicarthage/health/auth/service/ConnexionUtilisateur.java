package tn.enicarthage.health.auth.service;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.enicarthage.health.auth.domain.Utilisateur;
import tn.enicarthage.health.auth.repository.UtilisateurRepository;


@Service
public class ConnexionUtilisateur {

    private static final int OCTETS_MAXIMUM = 72;

    private final UtilisateurRepository comptes;
    private final PasswordEncoder hachage;
    private final String hacheFictif;

    public ConnexionUtilisateur(UtilisateurRepository comptes, PasswordEncoder hachage) {
        this.comptes = comptes;
        this.hachage = hachage;
        this.hacheFictif = hachage.encode(UUID.randomUUID().toString());
    }


    public Optional<Utilisateur> verifier(String identifiant, String motDePasse) {
        if (motDePasse.getBytes(StandardCharsets.UTF_8).length > OCTETS_MAXIMUM) {
            return Optional.empty();
        }
        Optional<Utilisateur> compte = comptes.findById(identifiant);
        boolean correct = hachage.matches(motDePasse,
                compte.map(Utilisateur::getMotDePasseHache).orElse(hacheFictif));
        return correct ? compte : Optional.empty();
    }
}
