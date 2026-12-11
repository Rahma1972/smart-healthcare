package tn.enicarthage.health.portal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;

@Entity
public class RendezVous {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private ProfilPatient patient;

    @OneToOne(optional = false)
    @JoinColumn(unique = true)
    private Creneau creneau;

    private String motif;

    /** Renseigné pour un rendez-vous d'urgence ; unique pour éviter les doublons. */
    @Column(unique = true)
    private String alerteId;

    protected RendezVous() { }

    public RendezVous(ProfilPatient patient, Creneau creneau, String motif, String alerteId) {
        this.patient = patient;
        this.creneau = creneau;
        this.motif = motif;
        this.alerteId = alerteId;
    }

    public void modifier(Creneau creneau, String motif) {
        this.creneau = creneau;
        this.motif = motif;
    }

    public Long getId() { return id; }
    public ProfilPatient getPatient() { return patient; }
    public Creneau getCreneau() { return creneau; }
    public String getMotif() { return motif; }
    public String getAlerteId() { return alerteId; }
    public boolean estUrgent() { return alerteId != null; }
}
