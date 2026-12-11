package tn.enicarthage.health.telemetry.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public class Diffuseur<T> {
    private final Set<Abonne<T>> abonnes = new LinkedHashSet<>();

    public synchronized void abonner(Abonne<T> abonne, Supplier<List<T>> rejeu) {
        abonnes.add(abonne);
        try {
            rejeu.get().forEach(abonne::recevoir);
        } catch (RuntimeException e) {
            abonnes.remove(abonne);
            throw e;
        }
    }

    public synchronized void publier(T element) {
        for (Abonne<T> abonne : new ArrayList<>(abonnes)) {
            try {
                abonne.recevoir(element);
            } catch (RuntimeException e) {
                abonnes.remove(abonne);
            }
        }
    }

    public synchronized void retirer(Abonne<T> abonne) {
        abonnes.remove(abonne);
    }

    public synchronized void fermer() {
        for (Abonne<T> abonne : new ArrayList<>(abonnes)) {
            try {
                abonne.terminer();
            } catch (RuntimeException e) {
            }
        }
        abonnes.clear();
    }

    public synchronized int nombreAbonnes() {
        return abonnes.size();
    }
}
