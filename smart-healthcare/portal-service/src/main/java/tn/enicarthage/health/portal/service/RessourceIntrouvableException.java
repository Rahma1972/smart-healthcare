package tn.enicarthage.health.portal.service;

/** Ressource demandée absente (404). */
public class RessourceIntrouvableException extends RuntimeException {
    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
