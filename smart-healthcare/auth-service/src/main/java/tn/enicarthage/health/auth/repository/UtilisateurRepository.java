package tn.enicarthage.health.auth.repository;

import java.util.Optional;
import org.springframework.data.repository.Repository;
import tn.enicarthage.health.auth.domain.Utilisateur;

public interface UtilisateurRepository extends Repository<Utilisateur, String> {

    <S extends Utilisateur> S save(S utilisateur);

    Optional<Utilisateur> findById(String identifiant);
}
