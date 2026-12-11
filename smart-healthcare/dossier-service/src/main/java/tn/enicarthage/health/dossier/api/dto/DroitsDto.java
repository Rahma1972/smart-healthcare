package tn.enicarthage.health.dossier.api.dto;

import tn.enicarthage.health.dossier.service.Droits;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "droits", propOrder = {"droitsValides", "tauxRemboursement", "motif"})
public class DroitsDto {
    private boolean droitsValides;
    private TauxRemboursement tauxRemboursement;
    @XmlElement(required = true) private String motif;

    public static DroitsDto de(Droits droits) {
        DroitsDto d = new DroitsDto();
        d.droitsValides = droits.valides();
        d.tauxRemboursement = TauxRemboursement.de(droits.taux());
        d.motif = droits.motif();
        return d;
    }
}
