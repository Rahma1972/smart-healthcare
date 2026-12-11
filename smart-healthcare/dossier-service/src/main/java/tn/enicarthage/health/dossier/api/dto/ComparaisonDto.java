package tn.enicarthage.health.dossier.api.dto;

import tn.enicarthage.health.dossier.service.Comparaison;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "comparaisonGaranties",
        propOrder = {"codeActe", "montant", "optionA", "optionB", "ecartPartCnam"})
public class ComparaisonDto {
    private String codeActe;
    private BigDecimal montant;
    private OptionGarantieDto optionA;
    private OptionGarantieDto optionB;
    /** Part CNAM de l'option A moins celle de l'option B. */
    private BigDecimal ecartPartCnam;

    public static ComparaisonDto de(Comparaison c) {
        ComparaisonDto d = new ComparaisonDto();
        d.codeActe = c.optionA().acte().code();
        d.montant = c.optionA().montant();
        d.optionA = OptionGarantieDto.de(c.priseEnChargeA(), c.optionA());
        d.optionB = OptionGarantieDto.de(c.priseEnChargeB(), c.optionB());
        d.ecartPartCnam = c.optionA().partCnam().subtract(c.optionB().partCnam());
        return d;
    }
}
