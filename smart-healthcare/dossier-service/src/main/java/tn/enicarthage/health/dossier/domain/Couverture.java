package tn.enicarthage.health.dossier.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDate;

@Entity
public class Couverture {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private Patient patient;

    @Enumerated(EnumType.STRING)
    private PriseEnCharge priseEnCharge;

    private LocalDate dateDebut;
    private LocalDate dateFin;

    protected Couverture() { }

    public Couverture(Patient patient, PriseEnCharge priseEnCharge, LocalDate dateDebut, LocalDate dateFin) {
        this.patient = patient;
        this.priseEnCharge = priseEnCharge;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
    }

    /** Bornes incluses. */
    public boolean couvre(LocalDate date) {
        return !date.isBefore(dateDebut) && !date.isAfter(dateFin);
    }

    public PriseEnCharge getPriseEnCharge() { return priseEnCharge; }
}
