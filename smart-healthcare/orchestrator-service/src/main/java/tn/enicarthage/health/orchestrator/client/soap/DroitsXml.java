package tn.enicarthage.health.orchestrator.client.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "droits", propOrder = {"droitsValides", "tauxRemboursement", "motif"})
public class DroitsXml {
    public boolean droitsValides;
    public Integer tauxRemboursement;
    @XmlElement(required = true)
    public String motif;
}
