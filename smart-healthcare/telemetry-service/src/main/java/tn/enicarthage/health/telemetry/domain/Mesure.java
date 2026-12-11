package tn.enicarthage.health.telemetry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/** Une mesure biométrique. Une valeur nulle signifie que le capteur ne l'a pas mesurée. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"capteur_id", "horodatage"}),
       indexes = @Index(columnList = "patient_id, horodatage"))
public class Mesure {
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "capteur_id", nullable = false)
    private String capteurId;

    @Column(name = "patient_id", nullable = false)
    private String patientId;

    private Integer frequenceCardiaque;
    private Integer spo2;
    private Integer frequenceRespiratoire;
    private boolean chute;

    @Column(nullable = false)
    private Instant horodatage;

    protected Mesure() { }

    public Mesure(String capteurId, String patientId, Integer frequenceCardiaque, Integer spo2,
                  Integer frequenceRespiratoire, boolean chute, Instant horodatage) {
        this.capteurId = capteurId;
        this.patientId = patientId;
        this.frequenceCardiaque = frequenceCardiaque;
        this.spo2 = spo2;
        this.frequenceRespiratoire = frequenceRespiratoire;
        this.chute = chute;
        this.horodatage = horodatage;
    }

    public Long getId() { return id; }
    public String getCapteurId() { return capteurId; }
    public String getPatientId() { return patientId; }
    public Integer getFrequenceCardiaque() { return frequenceCardiaque; }
    public Integer getSpo2() { return spo2; }
    public Integer getFrequenceRespiratoire() { return frequenceRespiratoire; }
    public boolean isChute() { return chute; }
    public Instant getHorodatage() { return horodatage; }
}
