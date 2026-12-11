package tn.enicarthage.health.portal.api.dto;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import java.util.List;
import java.util.function.Function;

/** Représentation d'une collection de ressources. */
@JsonRootName("liste")
public final class Liste<T> {
    private final List<T> elements;

    private Liste(List<T> elements) {
        this.elements = elements;
    }

    public static <S, T> Liste<T> de(List<S> sources, Function<S, T> conversion) {
        return new Liste<>(sources.stream().map(conversion).toList());
    }

    public int getTotal() {
        return elements.size();
    }

    @JacksonXmlElementWrapper(localName = "elements")
    @JacksonXmlProperty(localName = "element")
    public List<T> getElements() {
        return elements;
    }
}
