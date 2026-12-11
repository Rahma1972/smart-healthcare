package tn.enicarthage.health.portal.service;

import tn.enicarthage.health.portal.domain.Creneau;
import tn.enicarthage.health.portal.domain.Medecin;
import tn.enicarthage.health.portal.repository.CreneauRepository;
import tn.enicarthage.health.portal.repository.MedecinRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CreneauService {
    private static final int DUREE_MAX = 120;

    private final CreneauRepository creneaux;
    private final MedecinRepository medecins;
    private final Clock horloge;

    public CreneauService(CreneauRepository creneaux, MedecinRepository medecins, Clock horloge) {
        this.creneaux = creneaux;
        this.medecins = medecins;
        this.horloge = horloge;
    }

    public List<Medecin> listerMedecins() {
        return medecins.findAll();
    }

    public Medecin lireMedecin(String id) {
        return medecins.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Médecin inconnu : " + id));
    }

    public Creneau lire(Long id) {
        return creneaux.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Créneau inconnu : " + id));
    }

    /** Créneaux libres à venir, filtrés au besoin par médecin et par jour. */
    public List<Creneau> disponibles(String medecinId, LocalDate jour) {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        LocalDateTime du = maintenant;
        LocalDateTime au = maintenant.plusYears(1);
        if (jour != null) {
            du = jour.atStartOfDay().isAfter(maintenant) ? jour.atStartOfDay() : maintenant;
            au = jour.plusDays(1).atStartOfDay().minusNanos(1000);
        }
        if (du.isAfter(au)) {
            return List.of();
        }
        return creneaux.findByDisponibleTrueAndDebutBetweenOrderByDebut(du, au).stream()
                .filter(c -> medecinId == null || c.getMedecin().getId().equals(medecinId))
                .toList();
    }

    @Transactional
    public Creneau ouvrir(String medecinId, LocalDateTime debut, int dureeMinutes) {
        Medecin medecin = medecins.findById(medecinId)
                .orElseThrow(() -> new RequeteInvalideException("Médecin inconnu : " + medecinId));
        if (!debut.isAfter(LocalDateTime.now(horloge))) {
            throw new RequeteInvalideException("Un créneau doit commencer dans le futur");
        }
        LocalDateTime fin = debut.plusMinutes(dureeMinutes);
        boolean chevauche = creneaux
                .findByMedecin_IdAndDebutBetween(medecinId, debut.minusMinutes(DUREE_MAX), fin)
                .stream()
                .anyMatch(c -> c.getDebut().isBefore(fin) && c.fin().isAfter(debut));
        if (chevauche) {
            throw new ConflitException("Ce médecin a déjà un créneau sur cette plage horaire");
        }
        return creneaux.save(new Creneau(medecin, debut, dureeMinutes));
    }
}
