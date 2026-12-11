package tn.enicarthage.health.portal.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Medecin {
    @Id
    private String id;
    private String nom;
    private String specialite;

    protected Medecin() { }

    public Medecin(String id, String nom, String specialite) {
        this.id = id;
        this.nom = nom;
        this.specialite = specialite;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getSpecialite() { return specialite; }
}
