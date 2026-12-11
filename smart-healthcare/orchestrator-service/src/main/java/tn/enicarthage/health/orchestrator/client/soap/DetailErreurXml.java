package tn.enicarthage.health.orchestrator.client.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Type XML detailErreur, contenu des SOAP Fault. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "detailErreur", propOrder = {"code", "message"})
public class DetailErreurXml {
    public String code;
    public String message;
}
