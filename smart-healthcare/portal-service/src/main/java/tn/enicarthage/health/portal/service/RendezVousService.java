package tn.enicarthage.health.portal.service;

import tn.enicarthage.health.portal.domain.Creneau;
import tn.enicarthage.health.portal.domain.ProfilPatient;
import tn.enicarthage.health.portal.domain.RendezVous;
import tn.enicarthage.health.portal.repository.CreneauRepository;
import tn.enicarthage.health.portal.repository.ProfilPatientRepository;
import tn.enicarthage.health.portal.repository.RendezVousRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RendezVousService {
    private final RendezVousRepository rendezVous;
    private final CreneauRepository creneaux;
    private final ProfilPatientRepository patients;
    private final Clock horloge;

    public RendezVousService(RendezVousRepository rendezVous, CreneauRepository creneaux,
                             ProfilPatientRepository patients, Clock horloge) {
        this.rendezVous = rendezVous;
        this.creneaux = creneaux;
        this.patients = patients;
        this.horloge = horloge;
    }

    public List<RendezVous> lister(String patientId) {
        return rendezVous.findByPatient_IdOrderByCreneauDebut(patientId);
    }

    public RendezVous lire(Long id) {
        return rendezVous.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Rendez-vous inconnu : " + id));
    }

    /**
     * Réservation. Avec un identifiant d'alerte (urgence), le créneau est facultatif :
     * le premier créneau libre est choisi, et rejouer la demande ne crée pas de doublon.
     */
    @Transactional
    public Resultat<RendezVous> reserver(String patientId, Long creneauId, String motif, String alerteId) {
        if (alerteId != null) {
            Optional<RendezVous> existant = rendezVous.findByAlerteId(alerteId);
            if (existant.isPresent()) {
                if (!existant.get().getPatient().getId().equals(patientId)) {
                    throw new ConflitException("Cette alerte concerne déjà un autre patient");
                }
                return new Resultat<>(existant.get(), false);
            }
        }
        ProfilPatient patient = patients.findById(patientId)
                .orElseThrow(() -> new RequeteInvalideException("Patient inconnu : " + patientId));
        Creneau creneau;
        if (creneauId != null) {
            creneau = creneauReservable(creneauId);
        } else if (alerteId != null) {
            creneau = premierCreneauLibre();
        } else {
            throw new RequeteInvalideException("creneauId est obligatoire hors urgence");
        }
        creneau.reserver();
        return new Resultat<>(
                rendezVous.save(new RendezVous(patient, creneau, motif, alerteId)), true);
    }

    @Transactional
    public RendezVous modifier(Long id, Long creneauId, String motif) {
        RendezVous rdv = lire(id);
        Creneau ancien = rdv.getCreneau();
        Creneau nouveau = ancien;
        if (!ancien.getId().equals(creneauId)) {
            nouveau = creneauReservable(creneauId);
            nouveau.reserver();
            ancien.liberer();
        }
        rdv.modifier(nouveau, motif);
        return rdv;
    }

    @Transactional
    public void annuler(Long id) {
        RendezVous rdv = lire(id);
        rdv.getCreneau().liberer();
        rendezVous.delete(rdv);
    }

    private Creneau creneauReservable(Long id) {
        Creneau creneau = creneaux.findById(id)
                .orElseThrow(() -> new RequeteInvalideException("Créneau inconnu : " + id));
        if (!creneau.isDisponible()) {
            throw new ConflitException("Ce créneau est déjà pris");
        }
        if (!creneau.getDebut().isAfter(LocalDateTime.now(horloge))) {
            throw new ConflitException("Ce créneau est passé");
        }
        return creneau;
    }

    private Creneau premierCreneauLibre() {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        return creneaux
                .findByDisponibleTrueAndDebutBetweenOrderByDebut(maintenant, maintenant.plusYears(1))
                .stream()
                .findFirst()
                .orElseThrow(() -> new ConflitException("Aucun créneau libre"));
    }
}
