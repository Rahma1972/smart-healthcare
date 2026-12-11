package tn.enicarthage.health.dossier.domain;

import java.math.BigDecimal;

/** Lettres-clés de cotation. Tarifs en dinars : valeurs de SIMULATION, non officielles. */
public enum LettreCle {
    C("45.000"), CS("60.000"), V("55.000"), K("3.500"), KC("4.000"), B("0.350"), Z("3.000");

    private final BigDecimal tarif;

    LettreCle(String tarif) {
        this.tarif = new BigDecimal(tarif);
    }

    public BigDecimal tarif() {
        return tarif;
    }
}
