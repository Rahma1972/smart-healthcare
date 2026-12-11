package tn.enicarthage.health.dashboard.domain;

import java.util.List;

/** Identité et données médicales certifiées (service SOAP). */
public record DossierPatient(String nom, String prenom, String dateNaissance,
                             String groupeSanguin, List<String> allergies,
                             List<String> antecedents) {
}
