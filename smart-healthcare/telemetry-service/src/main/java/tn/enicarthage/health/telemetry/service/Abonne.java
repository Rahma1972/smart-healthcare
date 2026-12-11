package tn.enicarthage.health.telemetry.service;

/** Destinataire d'un flux en direct. */
public interface Abonne<T> {
    void recevoir(T element);

    void terminer();
}
