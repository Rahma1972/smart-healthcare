package tn.enicarthage.health.portal.service;

/** La demande contredit l'état actuel d'une ressource (409). */
public class ConflitException extends RuntimeException {
    public ConflitException(String message) {
        super(message);
    }
}
