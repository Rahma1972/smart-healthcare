package tn.enicarthage.health.sensor;

import tn.enicarthage.health.telemetry.Constante;
import java.util.Random;

/**
 * Valeurs biométriques inventées. Chaque scénario commence normalement ; l'anomalie dure
 * de la 6e à la 15e mesure de chaque cycle de 30, puis les valeurs redeviennent normales.
 */
enum Scenario {
    NORMAL, MODERE, CARDIAQUE, RESPIRATOIRE, CHUTE;

    static final int DEBUT = 5;
    static final int FIN = 15;
    static final int CYCLE = 30;

    static Scenario lire(String nom) {
        return valueOf(nom.trim().toUpperCase());
    }

    /** Complète la mesure numéro n (à partir de 0). */
    void remplir(Constante.Builder mesure, int n, Random hasard) {
        int rang = n % CYCLE;
        boolean anomalie = rang >= DEBUT && rang < FIN;
        int fc = entre(hasard, 65, 90);
        int spo2 = entre(hasard, 96, 99);
        int fr = entre(hasard, 13, 18);
        if (anomalie) {
            switch (this) {
                case MODERE -> fc = entre(hasard, 115, 125);
                case CARDIAQUE -> fc = entre(hasard, 140, 175);
                case RESPIRATOIRE -> {
                    spo2 = entre(hasard, 80, 88);
                    fr = entre(hasard, 31, 36);
                }
                default -> { }
            }
        }
        mesure.setFrequenceCardiaque(fc)
                .setSpo2(spo2)
                .setFrequenceRespiratoire(fr)
                // La chute est un événement ponctuel
                .setChute(this == CHUTE && rang == DEBUT);
    }

    private static int entre(Random hasard, int min, int max) {
        return min + hasard.nextInt(max - min + 1);
    }
}
