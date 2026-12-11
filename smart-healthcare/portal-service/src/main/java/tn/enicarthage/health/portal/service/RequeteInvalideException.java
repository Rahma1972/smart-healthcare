package tn.enicarthage.health.portal.service;

/** Donnée incorrecte (400). */
public class RequeteInvalideException extends RuntimeException {
    public RequeteInvalideException(String message) {
        super(message);
    }
}
