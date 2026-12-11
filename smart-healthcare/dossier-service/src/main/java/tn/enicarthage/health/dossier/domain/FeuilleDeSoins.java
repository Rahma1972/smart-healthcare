package tn.enicarthage.health.dossier.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class FeuilleDeSoins {
    @Id
    @GeneratedValue
    private Long id;

    @Column(unique = true)
    private String numero;

    @ManyToOne(optional = false)
    private Patient patient;

    private String medecinId;
    private LocalDate dateSoin;

    @Column(precision = 12, scale = 3)
    private BigDecimal montantTotal;
    @Column(precision = 12, scale = 3)
    private BigDecimal partCnam;
    @Column(precision = 12, scale = 3)
    private BigDecimal resteACharge;

    @Column(length = 64)
    private String empreinte;

    /** Document XML validé par le XSD, base de l'empreinte. */
    @Lob
    private String contenuXml;

    protected FeuilleDeSoins() { }

    public FeuilleDeSoins(Patient patient, String medecinId, LocalDate dateSoin,
                          BigDecimal montantTotal, BigDecimal partCnam, BigDecimal resteACharge) {
        this.patient = patient;
        this.medecinId = medecinId;
        this.dateSoin = dateSoin;
        this.montantTotal = montantTotal;
        this.partCnam = partCnam;
        this.resteACharge = resteACharge;
    }

    public void certifier(String numero, String contenuXml, String empreinte) {
        this.numero = numero;
        this.contenuXml = contenuXml;
        this.empreinte = empreinte;
    }

    public Long getId() { return id; }
    public String getNumero() { return numero; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public BigDecimal getPartCnam() { return partCnam; }
    public BigDecimal getResteACharge() { return resteACharge; }
    public String getEmpreinte() { return empreinte; }
}
