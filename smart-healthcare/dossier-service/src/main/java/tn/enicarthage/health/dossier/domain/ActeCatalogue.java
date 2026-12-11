package tn.enicarthage.health.dossier.domain;

import java.util.Arrays;
import java.util.Optional;

/** Catalogue des actes simulés. */
public enum ActeCatalogue {
    CONS_GEN("CONS-GEN", "Consultation de médecine générale", LettreCle.C, 1, CategorieActe.CONSULTATION),
    CONS_CARD("CONS-CARD", "Consultation de cardiologie", LettreCle.CS, 1, CategorieActe.CONSULTATION),
    CONS_URG("CONS-URG", "Consultation d'urgence", LettreCle.CS, 1, CategorieActe.URGENCE),
    URG_DOM("URG-DOM", "Intervention d'urgence à domicile", LettreCle.V, 2, CategorieActe.URGENCE),
    ECG("ECG", "Électrocardiogramme", LettreCle.K, 12, CategorieActe.EXPLORATION),
    BIO_NFS("BIO-NFS", "Numération formule sanguine", LettreCle.B, 30, CategorieActe.BIOLOGIE),
    RAD_THX("RAD-THX", "Radiographie du thorax", LettreCle.Z, 15, CategorieActe.EXPLORATION),
    CHIR_MIN("CHIR-MIN", "Petite chirurgie", LettreCle.KC, 20, CategorieActe.CHIRURGIE);

    private final String code;
    private final String libelle;
    private final LettreCle lettreCle;
    private final int coefficient;
    private final CategorieActe categorie;

    ActeCatalogue(String code, String libelle, LettreCle lettreCle, int coefficient, CategorieActe categorie) {
        this.code = code;
        this.libelle = libelle;
        this.lettreCle = lettreCle;
        this.coefficient = coefficient;
        this.categorie = categorie;
    }

    public static Optional<ActeCatalogue> parCode(String code) {
        return Arrays.stream(values()).filter(a -> a.code.equals(code)).findFirst();
    }

    public String code() { return code; }
    public String libelle() { return libelle; }
    public LettreCle lettreCle() { return lettreCle; }
    public int coefficient() { return coefficient; }
    public CategorieActe categorie() { return categorie; }
}
