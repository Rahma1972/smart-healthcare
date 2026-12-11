package tn.enicarthage.health.sensor;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Réglages lus sur la ligne de commande (--nom=valeur), puis dans les variables
 * d'environnement (SIM_NOM), puis dans les valeurs par défaut.
 */
final class Options {
    private final Map<String, String> arguments = new HashMap<>();

    Options(String[] args, Set<String> connus) {
        for (String argument : args) {
            int egal = argument.indexOf('=');
            if (!argument.startsWith("--") || egal < 0 || !connus.contains(argument.substring(2, egal))) {
                throw new IllegalArgumentException("Option inconnue : " + argument
                        + " (options : " + connus.stream().sorted().toList() + ", forme --nom=valeur)");
            }
            arguments.put(argument.substring(2, egal), argument.substring(egal + 1));
        }
    }

    String texte(String nom, String defaut) {
        String valeur = arguments.get(nom);
        if (valeur == null) {
            valeur = System.getenv("SIM_" + nom.toUpperCase().replace('-', '_'));
        }
        return valeur == null || valeur.isBlank() ? defaut : valeur;
    }

    int entier(String nom, int defaut) {
        return Integer.parseInt(texte(nom, Integer.toString(defaut)));
    }
}
