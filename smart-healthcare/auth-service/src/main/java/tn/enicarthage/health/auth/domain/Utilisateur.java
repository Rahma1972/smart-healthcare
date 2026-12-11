package tn.enicarthage.health.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Un compte. Le mot de passe n'est jamais enregistré en clair. */
@Entity
public class Utilisateur {
    @Id
    private String identifiant;
    @Column(nullable = false)
    private String motDePasseHache;
    @Column(nullable = false)
    private String role;
    /** Renseigné seulement pour un patient. */
    private String patientId;

    protected Utilisateur() { }

    public Utilisateur(String identifiant, String motDePasseHache, String role, String patientId) {
        this.identifiant = identifiant;
        this.motDePasseHache = motDePasseHache;
        this.role = role;
        this.patientId = patientId;
    }

    public String getIdentifiant() { return identifiant; }
    public String getMotDePasseHache() { return motDePasseHache; }
    public String getRole() { return role; }
    public String getPatientId() { return patientId; }
}
