package tn.enicarthage.health.portal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

@Entity
public class DemandeAmbulance {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private ProfilPatient patient;

    @Column(unique = true, nullable = false)
    private String alerteId;

    private String adresse;
    private String motif;

    @Enumerated(EnumType.STRING)
    private StatutAmbulance statut = StatutAmbulance.DEMANDEE;

    private LocalDateTime demandeeLe;

    protected DemandeAmbulance() { }

    public DemandeAmbulance(ProfilPatient patient, String alerteId, String adresse, String motif,
                            LocalDateTime demandeeLe) {
        this.patient = patient;
        this.alerteId = alerteId;
        this.adresse = adresse;
        this.motif = motif;
        this.demandeeLe = demandeeLe;
    }

    public void avancer(StatutAmbulance nouveau) { this.statut = nouveau; }

    public Long getId() { return id; }
    public ProfilPatient getPatient() { return patient; }
    public String getAlerteId() { return alerteId; }
    public String getAdresse() { return adresse; }
    public String getMotif() { return motif; }
    public StatutAmbulance getStatut() { return statut; }
    public LocalDateTime getDemandeeLe() { return demandeeLe; }
}
