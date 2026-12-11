package tn.enicarthage.health.dossier.api.dto;

import tn.enicarthage.health.dossier.domain.FeuilleDeSoins;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "feuilleDeSoinsEmise",
        propOrder = {"numero", "montantTotal", "partCnam", "resteACharge", "empreinte"})
public class FeuilleDeSoinsDto {
    private String numero;
    private BigDecimal montantTotal;
    private BigDecimal partCnam;
    private BigDecimal resteACharge;
    private String empreinte;

    public static FeuilleDeSoinsDto de(FeuilleDeSoins f) {
        FeuilleDeSoinsDto d = new FeuilleDeSoinsDto();
        d.numero = f.getNumero();
        d.montantTotal = f.getMontantTotal();
        d.partCnam = f.getPartCnam();
        d.resteACharge = f.getResteACharge();
        d.empreinte = f.getEmpreinte();
        return d;
    }
}
