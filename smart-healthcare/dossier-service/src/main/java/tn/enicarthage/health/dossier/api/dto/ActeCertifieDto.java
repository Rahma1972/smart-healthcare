package tn.enicarthage.health.dossier.api.dto;

import tn.enicarthage.health.dossier.domain.ActeMedical;
import tn.enicarthage.health.dossier.domain.LettreCle;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlSchemaType;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigDecimal;
import java.time.LocalDate;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "acteCertifie", propOrder = {"numeroFeuille", "dateSoin", "code", "libelle",
        "lettreCle", "coefficient", "montant", "empreinte"})
public class ActeCertifieDto {
    private String numeroFeuille;
    @XmlSchemaType(name = "date")
    @XmlJavaTypeAdapter(LocalDateAdapter.class)
    private LocalDate dateSoin;
    private String code;
    private String libelle;
    private LettreCle lettreCle;
    private int coefficient;
    private BigDecimal montant;
    private String empreinte;

    public static ActeCertifieDto de(ActeMedical a) {
        ActeCertifieDto d = new ActeCertifieDto();
        d.numeroFeuille = a.getFeuille().getNumero();
        d.dateSoin = a.getDateSoin();
        d.code = a.getCodeActe();
        d.libelle = a.getLibelle();
        d.lettreCle = a.getLettreCle();
        d.coefficient = a.getCoefficient();
        d.montant = a.getMontant();
        d.empreinte = a.getFeuille().getEmpreinte();
        return d;
    }
}
