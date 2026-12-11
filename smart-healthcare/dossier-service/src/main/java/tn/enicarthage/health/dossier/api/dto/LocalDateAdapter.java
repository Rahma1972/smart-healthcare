package tn.enicarthage.health.dossier.api.dto;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;
import java.time.LocalDate;

/** JAXB ne connaît pas LocalDate : conversion au format AAAA-MM-JJ. */
public class LocalDateAdapter extends XmlAdapter<String, LocalDate> {
    @Override
    public LocalDate unmarshal(String valeur) {
        return valeur == null || valeur.isBlank() ? null : LocalDate.parse(valeur.trim());
    }

    @Override
    public String marshal(LocalDate date) {
        return date == null ? null : date.toString();
    }
}
