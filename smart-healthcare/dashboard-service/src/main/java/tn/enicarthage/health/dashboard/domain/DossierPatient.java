package tn.enicarthage.health.dashboard.domain;

import java.util.List;

public record DossierPatient(String nom, String prenom, String dateNaissance,
                             String groupeSanguin, List<String> allergies,
                             List<String> antecedents) {
}
