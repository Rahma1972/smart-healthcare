package tn.enicarthage.health.dossier.domain;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
public class Patient {
    @Id
    private String id;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String matriculeCnam;
    private String codeVignette;
    private String groupeSanguin;

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> allergies = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> antecedents = new LinkedHashSet<>();

    protected Patient() { }

    public Patient(String id, String nom, String prenom, LocalDate dateNaissance, String matriculeCnam,
                   String codeVignette, String groupeSanguin, List<String> allergies, List<String> antecedents) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.matriculeCnam = matriculeCnam;
        this.codeVignette = codeVignette;
        this.groupeSanguin = groupeSanguin;
        this.allergies.addAll(allergies);
        this.antecedents.addAll(antecedents);
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getMatriculeCnam() { return matriculeCnam; }
    public String getCodeVignette() { return codeVignette; }
    public String getGroupeSanguin() { return groupeSanguin; }
    public Set<String> getAllergies() { return allergies; }
    public Set<String> getAntecedents() { return antecedents; }
}
