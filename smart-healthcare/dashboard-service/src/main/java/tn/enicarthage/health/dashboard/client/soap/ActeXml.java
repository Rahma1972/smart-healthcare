package tn.enicarthage.health.dashboard.client.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Type XML acteCertifie du WSDL. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "acteCertifie", propOrder = {"numeroFeuille", "dateSoin", "code", "libelle",
        "lettreCle", "coefficient", "montant", "empreinte"})
public class ActeXml {
    public String numeroFeuille;
    public String dateSoin;
    public String code;
    public String libelle;
    public String lettreCle;
    public int coefficient;
    public BigDecimal montant;
    public String empreinte;
}
