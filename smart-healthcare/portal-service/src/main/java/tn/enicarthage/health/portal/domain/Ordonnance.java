package tn.enicarthage.health.portal.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Ordonnance {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private ProfilPatient patient;

    @ManyToOne(optional = false)
    private Medecin medecin;

    private LocalDate dateEmission;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "ordonnance_id")
    private List<Prescription> prescriptions = new ArrayList<>();

    protected Ordonnance() { }

    public Ordonnance(ProfilPatient patient, Medecin medecin, LocalDate dateEmission,
                      List<Prescription> prescriptions) {
        this.patient = patient;
        this.medecin = medecin;
        this.dateEmission = dateEmission;
        this.prescriptions.addAll(prescriptions);
    }

    public Long getId() { return id; }
    public ProfilPatient getPatient() { return patient; }
    public Medecin getMedecin() { return medecin; }
    public LocalDate getDateEmission() { return dateEmission; }
    public List<Prescription> getPrescriptions() { return prescriptions; }
}
