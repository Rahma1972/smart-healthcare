package tn.enicarthage.health.dossier.api.dto;

import tn.enicarthage.health.dossier.domain.PriseEnCharge;
import tn.enicarthage.health.dossier.service.LigneActe;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "optionGarantie",
        propOrder = {"priseEnCharge", "tauxRemboursement", "partCnam", "resteACharge"})
public class OptionGarantieDto {
    private PriseEnCharge priseEnCharge;
    private TauxRemboursement tauxRemboursement;
    private BigDecimal partCnam;
    private BigDecimal resteACharge;

    static OptionGarantieDto de(PriseEnCharge priseEnCharge, LigneActe ligne) {
        OptionGarantieDto d = new OptionGarantieDto();
        d.priseEnCharge = priseEnCharge;
        d.tauxRemboursement = TauxRemboursement.de(ligne.taux());
        d.partCnam = ligne.partCnam();
        d.resteACharge = ligne.montant().subtract(ligne.partCnam());
        return d;
    }
}
