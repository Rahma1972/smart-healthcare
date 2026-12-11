package tn.enicarthage.health.telemetry.service;

public interface Abonne<T> {
    void recevoir(T element);

    void terminer();
}
