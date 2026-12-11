package tn.enicarthage.health.orchestrator.client;

/**
 * Demandes au portail. L'identifiant d'alerte rend les deux appels rejouables sans doublon.
 * Chaque méthode renvoie l'identifiant de la ressource.
 */
public interface PortailClient {

    String demanderAmbulance(String patientId, String alerteId, String motif);

    String reserverUrgence(String patientId, String alerteId, String motif);
}
