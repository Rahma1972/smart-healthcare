package tn.enicarthage.health.telemetry.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Diffusion en mémoire vers les abonnés. Les méthodes sont synchronisées : un abonné
 * (donc son StreamObserver, qui n'est pas thread-safe) ne reçoit jamais deux appels à la fois.
 */
public class Diffuseur<T> {
    private final Set<Abonne<T>> abonnes = new LinkedHashSet<>();

    /**
     * Inscrit l'abonné puis lui envoie le rejeu. L'inscription vient en premier : un élément
     * créé au même moment peut arriver deux fois, mais ne peut pas être perdu.
     */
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
                // Un abonné défaillant ne doit pas priver les autres
                abonnes.remove(abonne);
            }
        }
    }

    public synchronized void retirer(Abonne<T> abonne) {
        abonnes.remove(abonne);
    }

    /** Termine proprement les flux, à l'arrêt du serveur. */
    public synchronized void fermer() {
        for (Abonne<T> abonne : new ArrayList<>(abonnes)) {
            try {
                abonne.terminer();
            } catch (RuntimeException e) {
                // Flux déjà fermé par le client
            }
        }
        abonnes.clear();
    }

    public synchronized int nombreAbonnes() {
        return abonnes.size();
    }
}
