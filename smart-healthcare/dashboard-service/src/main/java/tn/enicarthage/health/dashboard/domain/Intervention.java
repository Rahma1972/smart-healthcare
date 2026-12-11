package tn.enicarthage.health.dashboard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;

@Entity
public class Intervention {
    @Id
    private String id;
    @Column(nullable = false)
    private String patientId;
    @Column(nullable = false)
    private String alerteId;
    @Enumerated(EnumType.STRING)
    private Gravite gravite;
    @Enumerated(EnumType.STRING)
    @Column(name = "type_intervention")
    private TypeIntervention type;
    @Enumerated(EnumType.STRING)
    private StatutCouverture couverture;
    @Enumerated(EnumType.STRING)
    private StatutIntervention statut;
    private String referenceExterne;
    private Instant creeeLe;
    private Instant modifieeLe;

    protected Intervention() { }

    public Intervention(String id, DemandeIntervention demande, Instant maintenant) {
        this.id = id;
        this.patientId = demande.patientId();
        this.creeeLe = maintenant;
        appliquer(demande, maintenant);
    }

    public void appliquer(DemandeIntervention demande, Instant maintenant) {
        alerteId = demande.alerteId();
        gravite = demande.gravite();
        type = demande.type();
        couverture = demande.couverture();
        statut = demande.statut();
        referenceExterne = demande.referenceExterne();
        modifieeLe = maintenant;
    }

    public void cloturer(Instant maintenant) {
        statut = StatutIntervention.CLOTUREE;
        modifieeLe = maintenant;
    }

    public static Intervention modele(String patientId, StatutIntervention statut) {
        Intervention modele = new Intervention();
        modele.patientId = patientId;
        modele.statut = statut;
        return modele;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getAlerteId() { return alerteId; }
    public Gravite getGravite() { return gravite; }
    public TypeIntervention getType() { return type; }
    public StatutCouverture getCouverture() { return couverture; }
    public StatutIntervention getStatut() { return statut; }
    public String getReferenceExterne() { return referenceExterne; }
    public Instant getCreeeLe() { return creeeLe; }
    public Instant getModifieeLe() { return modifieeLe; }
}
