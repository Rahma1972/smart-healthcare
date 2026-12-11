package tn.enicarthage.health.telemetry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
public class Alerte {
    @Id
    private String id;

    @Column(nullable = false)
    private String patientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Gravite gravite;

    @Column(nullable = false)
    private String types;

    @Column(length = 500)
    private String motif;

    @ManyToOne(optional = false)
    private Mesure mesure;

    private Instant creeeLe;

    private Instant derniereAnomalie;

    private boolean acquittee;
    private Instant acquitteeLe;

    protected Alerte() { }

    public Alerte(String patientId, Gravite gravite, Set<TypeAnomalie> types, String motif,
                  Mesure mesure, Instant maintenant) {
        this.id = UUID.randomUUID().toString();
        this.patientId = patientId;
        this.gravite = gravite;
        this.types = types.stream().map(Enum::name).collect(Collectors.joining(","));
        this.motif = motif;
        this.mesure = mesure;
        this.creeeLe = maintenant;
        this.derniereAnomalie = maintenant;
    }

    public void signalerAnomalie(Instant instant) { this.derniereAnomalie = instant; }

    public boolean couvre(Set<TypeAnomalie> autres) {
        return Arrays.asList(types.split(",")).containsAll(autres.stream().map(Enum::name).toList());
    }

    public void acquitter(Instant instant) {
        this.acquittee = true;
        this.acquitteeLe = instant;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public Gravite getGravite() { return gravite; }
    public String getMotif() { return motif; }
    public Mesure getMesure() { return mesure; }
    public Instant getCreeeLe() { return creeeLe; }
    public Instant getDerniereAnomalie() { return derniereAnomalie; }
    public boolean isAcquittee() { return acquittee; }
    public Instant getAcquitteeLe() { return acquitteeLe; }
}
