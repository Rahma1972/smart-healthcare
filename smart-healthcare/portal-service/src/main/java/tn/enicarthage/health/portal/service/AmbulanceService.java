package tn.enicarthage.health.portal.service;

import tn.enicarthage.health.portal.domain.DemandeAmbulance;
import tn.enicarthage.health.portal.domain.ProfilPatient;
import tn.enicarthage.health.portal.domain.StatutAmbulance;
import tn.enicarthage.health.portal.repository.DemandeAmbulanceRepository;
import tn.enicarthage.health.portal.repository.ProfilPatientRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AmbulanceService {
    private final DemandeAmbulanceRepository demandes;
    private final ProfilPatientRepository patients;
    private final Clock horloge;

    public AmbulanceService(DemandeAmbulanceRepository demandes, ProfilPatientRepository patients,
                            Clock horloge) {
        this.demandes = demandes;
        this.patients = patients;
        this.horloge = horloge;
    }

    public DemandeAmbulance lire(Long id) {
        return demandes.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Demande inconnue : " + id));
    }

    /** Une seule demande par alerte. Sans adresse, celle du profil est utilisée. */
    @Transactional
    public Resultat<DemandeAmbulance> demander(String patientId, String alerteId, String adresse,
                                               String motif) {
        Optional<DemandeAmbulance> existante = demandes.findByAlerteId(alerteId);
        if (existante.isPresent()) {
            if (!existante.get().getPatient().getId().equals(patientId)) {
                throw new ConflitException("Cette alerte concerne déjà un autre patient");
            }
            return new Resultat<>(existante.get(), false);
        }
        ProfilPatient patient = patients.findById(patientId)
                .orElseThrow(() -> new RequeteInvalideException("Patient inconnu : " + patientId));
        String destination = adresse != null && !adresse.isBlank()
                ? adresse : patient.getAdresse() + ", " + patient.getVille();
        return new Resultat<>(demandes.save(new DemandeAmbulance(patient, alerteId, destination,
                motif, LocalDateTime.now(horloge))), true);
    }

    @Transactional
    public DemandeAmbulance changerStatut(Long id, StatutAmbulance statut) {
        DemandeAmbulance demande = lire(id);
        if (statut.ordinal() < demande.getStatut().ordinal()) {
            throw new ConflitException("Le statut ne peut pas revenir de "
                    + demande.getStatut() + " à " + statut);
        }
        demande.avancer(statut);
        return demande;
    }
}
