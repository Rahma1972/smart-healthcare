package tn.enicarthage.health.dossier.api.dto;

import tn.enicarthage.health.dossier.domain.LettreCle;
import tn.enicarthage.health.dossier.service.ActeSaisi;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "acteSaisi", propOrder = {"code", "lettreCle", "coefficient"})
public class ActeSaisiDto {
    @XmlElement(required = true) private String code;
    @XmlElement(required = true) private LettreCle lettreCle;
    @XmlElement(required = true) private int coefficient;

    public ActeSaisi versMetier() {
        return new ActeSaisi(code, lettreCle, coefficient);
    }
}
