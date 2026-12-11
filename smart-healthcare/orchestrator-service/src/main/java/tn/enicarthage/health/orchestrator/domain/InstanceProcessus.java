package tn.enicarthage.health.orchestrator.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;

/**
 * État enregistré du processus, une instance par alerte. Les services ne gardent rien en
 * mémoire (chapitre 2, service sans état) : après un arrêt, le processus reprend ici.
 */
@Entity
public class InstanceProcessus {
    private static final int LONGUEUR_TEXTE = 500;

    @Id
    private String alerteId;
    @Column(nullable = false)
    private String patientId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Gravite gravite;
    @Column(length = LONGUEUR_TEXTE)
    private String motif;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Etape etape;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutProcessus statut;

    @Enumerated(EnumType.STRING)
    private StatutCouverture couverture;
    @Column(length = LONGUEUR_TEXTE)
    private String motifCouverture;

    /** Gravité retenue pour l'intervention ; elle peut dépasser celle de l'alerte. */
    @Enumerated(EnumType.STRING)
    private Gravite graviteIntervention;
    @Enumerated(EnumType.STRING)
    @Column(name = "type_intervention")
    private TypeIntervention type;
    /** Identifiant de l'ambulance ou du rendez-vous dans le portail. */
    private String referenceExterne;
    /** Fiche du tableau de bord, connue dès sa première publication. */
    private String ficheId;
    private boolean actionManuelle;

    /** Échecs consécutifs de l'activité en cours. */
    private int echecs;
    @Column(length = LONGUEUR_TEXTE)
    private String derniereErreur;
    private Instant prochaineTentative;
    private Instant recueLe;

    protected InstanceProcessus() { }

    /** Réception d'une alerte. */
    public InstanceProcessus(AlerteRecue alerte, Instant maintenant) {
        alerteId = alerte.alerteId();
        patientId = alerte.patientId();
        gravite = alerte.gravite();
        motif = tronquer(alerte.motif());
        etape = Etape.RECUE;
        statut = StatutProcessus.EN_COURS;
        recueLe = maintenant;
        prochaineTentative = maintenant;
    }

    public boolean estActive() {
        return statut == StatutProcessus.EN_COURS || statut == StatutProcessus.EN_ATTENTE;
    }

    /** Active et arrivée à la date de sa prochaine tentative. */
    public boolean aExecuter(Instant maintenant) {
        return estActive() && !prochaineTentative.isAfter(maintenant);
    }

    public void couvertureVerifiee(Couverture resultat) {
        couverture = resultat.statut();
        motifCouverture = tronquer(resultat.motif());
        avancer(Etape.COUVERTURE_VERIFIEE);
    }

    public void actionRealisee(Gravite retenue, TypeIntervention action, String reference) {
        graviteIntervention = retenue;
        type = action;
        referenceExterne = reference;
        avancer(Etape.ACTION_REALISEE);
    }

    /** Le patient est déjà pris en charge : aucune nouvelle demande au portail. */
    public void priseEnChargeExistante(Gravite retenue, TypeIntervention action,
                                       StatutCouverture couvertureExistante, String reference) {
        couverture = couvertureExistante;
        actionRealisee(retenue, action, reference);
    }

    /** La fiche INCOMPLETE est visible, mais l'action reste à réaliser. */
    public void ficheIncompletePubliee(String id) {
        ficheId = id;
    }

    public void fichePubliee(String id) {
        ficheId = id;
        avancer(Etape.FICHE_PUBLIEE);
    }

    /** Refus définitif du portail : la fiche INCOMPLETE revient au personnel. */
    public void confieeAuPersonnel(String id, String raison) {
        actionManuelle = true;
        fichePubliee(id);
        derniereErreur = tronquer(raison);
    }

    /** La fiche a été clôturée par le personnel avant la fin du processus. */
    public void clotureeParLePersonnel() {
        avancer(Etape.FICHE_PUBLIEE);
    }

    public void acquittee() {
        etape = Etape.ACQUITTEE;
        statut = actionManuelle ? StatutProcessus.ACTION_MANUELLE : StatutProcessus.TERMINE;
        echecs = 0;
        prochaineTentative = null;
    }

    /** La télémétrie renvoie une alerte déjà traitée : son acquittement est à refaire. */
    public void reprendreAcquittement(Instant maintenant) {
        etape = Etape.FICHE_PUBLIEE;
        statut = StatutProcessus.EN_COURS;
        prochaineTentative = maintenant;
    }

    public void echec(String raison, Instant nouvelleTentative) {
        echecs++;
        derniereErreur = tronquer(raison);
        statut = StatutProcessus.EN_ATTENTE;
        prochaineTentative = nouvelleTentative;
    }

    private void avancer(Etape suivante) {
        etape = suivante;
        statut = StatutProcessus.EN_COURS;
        echecs = 0;
        derniereErreur = null;
    }

    private static String tronquer(String texte) {
        return texte == null || texte.length() <= LONGUEUR_TEXTE
                ? texte : texte.substring(0, LONGUEUR_TEXTE);
    }

    public String getAlerteId() { return alerteId; }
    public String getPatientId() { return patientId; }
    public Gravite getGravite() { return gravite; }
    public String getMotif() { return motif; }
    public Etape getEtape() { return etape; }
    public StatutProcessus getStatut() { return statut; }
    public StatutCouverture getCouverture() { return couverture; }
    public String getMotifCouverture() { return motifCouverture; }
    public Gravite getGraviteIntervention() { return graviteIntervention; }
    public TypeIntervention getType() { return type; }
    public String getReferenceExterne() { return referenceExterne; }
    public String getFicheId() { return ficheId; }
    public int getEchecs() { return echecs; }
    public String getDerniereErreur() { return derniereErreur; }
    public Instant getProchaineTentative() { return prochaineTentative; }
    public Instant getRecueLe() { return recueLe; }
}
