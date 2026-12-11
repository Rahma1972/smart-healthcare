package tn.enicarthage.health.dossier.service;

public class PatientInconnuException extends RuntimeException {
    public PatientInconnuException(String patientId) {
        super("Patient inconnu : " + patientId);
    }
}
