package tn.enicarthage.health.orchestrator.client;

public interface PortailClient {

    String demanderAmbulance(String patientId, String alerteId, String motif);

    String reserverUrgence(String patientId, String alerteId, String motif);
}
