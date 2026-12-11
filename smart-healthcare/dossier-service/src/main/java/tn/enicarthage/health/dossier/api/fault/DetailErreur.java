package tn.enicarthage.health.dossier.api.fault;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "detailErreur", propOrder = {"code", "message"})
public class DetailErreur {
    private String code;
    private String message;

    public DetailErreur() { }

    public DetailErreur(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
