package tn.enicarthage.health.dashboard.service;

import java.util.function.Supplier;


public final class Memo<T> implements Supplier<T> {
    private Supplier<T> source;
    private T valeur;
    private RuntimeException erreur;

    public Memo(Supplier<T> source) {
        this.source = source;
    }

    @Override
    public synchronized T get() {
        if (source != null) {
            try {
                valeur = source.get();
            } catch (RuntimeException e) {
                erreur = e;
            }
            source = null;
        }
        if (erreur != null) {
            throw erreur;
        }
        return valeur;
    }
}
