package tn.enicarthage.health.portal.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Coordonnées du patient. L'identifiant est celui attribué par dossier-service. */
@Entity
public class ProfilPatient {
    @Id
    private String id;
    private String nom;
    private String prenom;
    private String telephone;
    private String email;
    private String adresse;
    private String ville;
    private String contactUrgence;

    protected ProfilPatient() { }

    public ProfilPatient(String id, String nom, String prenom, String telephone, String email,
                         String adresse, String ville, String contactUrgence) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.telephone = telephone;
        this.email = email;
        this.adresse = adresse;
        this.ville = ville;
        this.contactUrgence = contactUrgence;
    }

    /** Mise à jour partielle : une valeur nulle laisse le champ inchangé. */
    public void modifierCoordonnees(String telephone, String email, String adresse,
                                    String ville, String contactUrgence) {
        if (telephone != null) this.telephone = telephone;
        if (email != null) this.email = email;
        if (adresse != null) this.adresse = adresse;
        if (ville != null) this.ville = ville;
        if (contactUrgence != null) this.contactUrgence = contactUrgence;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getTelephone() { return telephone; }
    public String getEmail() { return email; }
    public String getAdresse() { return adresse; }
    public String getVille() { return ville; }
    public String getContactUrgence() { return contactUrgence; }
}
