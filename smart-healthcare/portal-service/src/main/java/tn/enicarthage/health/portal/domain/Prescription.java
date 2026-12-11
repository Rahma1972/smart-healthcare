package tn.enicarthage.health.portal.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.LocalDate;

@Entity
public class Prescription {
    @Id
    @GeneratedValue
    private Long id;
    private String medicament;
    private String posologie;
    private LocalDate dateFin;

    protected Prescription() { }

    public Prescription(String medicament, String posologie, LocalDate dateFin) {
        this.medicament = medicament;
        this.posologie = posologie;
        this.dateFin = dateFin;
    }

    public Long getId() { return id; }
    public String getMedicament() { return medicament; }
    public String getPosologie() { return posologie; }
    public LocalDate getDateFin() { return dateFin; }
}
