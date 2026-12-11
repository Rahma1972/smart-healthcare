package tn.enicarthage.health.dossier.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class ActeMedical {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private Patient patient;

    @ManyToOne(optional = false)
    private FeuilleDeSoins feuille;

    private String codeActe;
    private String libelle;

    @Enumerated(EnumType.STRING)
    private LettreCle lettreCle;

    private int coefficient;

    @Column(precision = 12, scale = 3)
    private BigDecimal montant;

    private LocalDate dateSoin;

    protected ActeMedical() { }

    public ActeMedical(Patient patient, FeuilleDeSoins feuille, ActeCatalogue acte, int coefficient,
                       BigDecimal montant, LocalDate dateSoin) {
        this.patient = patient;
        this.feuille = feuille;
        this.codeActe = acte.code();
        this.libelle = acte.libelle();
        this.lettreCle = acte.lettreCle();
        this.coefficient = coefficient;
        this.montant = montant;
        this.dateSoin = dateSoin;
    }

    public FeuilleDeSoins getFeuille() { return feuille; }
    public String getCodeActe() { return codeActe; }
    public String getLibelle() { return libelle; }
    public LettreCle getLettreCle() { return lettreCle; }
    public int getCoefficient() { return coefficient; }
    public BigDecimal getMontant() { return montant; }
    public LocalDate getDateSoin() { return dateSoin; }
}
