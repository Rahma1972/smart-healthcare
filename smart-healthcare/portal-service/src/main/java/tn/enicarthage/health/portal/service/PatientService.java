package tn.enicarthage.health.portal.service;

import tn.enicarthage.health.portal.domain.Ordonnance;
import tn.enicarthage.health.portal.domain.ProfilPatient;
import tn.enicarthage.health.portal.repository.OrdonnanceRepository;
import tn.enicarthage.health.portal.repository.ProfilPatientRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PatientService {
    private final ProfilPatientRepository patients;
    private final OrdonnanceRepository ordonnances;

    public PatientService(ProfilPatientRepository patients, OrdonnanceRepository ordonnances) {
        this.patients = patients;
        this.ordonnances = ordonnances;
    }

    public ProfilPatient lire(String id) {
        return patients.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient inconnu : " + id));
    }

    @Transactional
    public ProfilPatient modifierCoordonnees(String id, String telephone, String email,
                                             String adresse, String ville, String contactUrgence) {
        ProfilPatient patient = lire(id);
        patient.modifierCoordonnees(telephone, email, adresse, ville, contactUrgence);
        return patient;
    }

    public List<Ordonnance> ordonnances(String patientId) {
        lire(patientId);
        return ordonnances.findByPatient_IdOrderByDateEmissionDesc(patientId);
    }
}
