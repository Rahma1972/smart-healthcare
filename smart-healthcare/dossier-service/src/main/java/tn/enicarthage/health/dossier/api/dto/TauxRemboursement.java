package tn.enicarthage.health.dossier.api.dto;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlEnumValue;
import jakarta.xml.bind.annotation.XmlType;

/** Apparaît dans le WSDL comme une énumération limitée à 80 et 50. */
@XmlType(name = "tauxRemboursement")
@XmlEnum(Integer.class)
public enum TauxRemboursement {
    @XmlEnumValue("80") QUATRE_VINGTS,
    @XmlEnumValue("50") CINQUANTE;

    public static TauxRemboursement de(Integer taux) {
        if (taux == null) {
            return null;
        }
        return switch (taux) {
            case 80 -> QUATRE_VINGTS;
            case 50 -> CINQUANTE;
            default -> throw new IllegalArgumentException("Taux non prévu : " + taux);
        };
    }
}
