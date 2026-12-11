package tn.enicarthage.health.telemetry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Capteur {
    @Id
    private String id;

    @Column(nullable = false)
    private String patientId;

    @Column(unique = true, nullable = false)
    private String empreinteCle;

    protected Capteur() { }

    public Capteur(String id, String patientId, String empreinteCle) {
        this.id = id;
        this.patientId = patientId;
        this.empreinteCle = empreinteCle;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
}
