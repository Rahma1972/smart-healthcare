package tn.enicarthage.health.telemetry.service;

import tn.enicarthage.health.telemetry.domain.Gravite;
import tn.enicarthage.health.telemetry.domain.Mesure;
import tn.enicarthage.health.telemetry.domain.TypeAnomalie;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class DetecteurSeuils {

    public Optional<Diagnostic> analyser(Mesure mesure) {
        List<Anomalie> anomalies = new ArrayList<>();
        Integer fc = mesure.getFrequenceCardiaque();
        Integer spo2 = mesure.getSpo2();
        Integer fr = mesure.getFrequenceRespiratoire();

        if (mesure.isChute()) {
            anomalies.add(new Anomalie(Gravite.CRITIQUE, TypeAnomalie.CHUTE, "Chute détectée"));
        }
        if (fc != null) {
            ajouter(anomalies, niveau(fc < 40 || fc > 130, fc < 50 || fc > 110),
                    TypeAnomalie.CARDIAQUE, "Anomalie cardiaque : " + fc + " bpm");
        }
        if (spo2 != null) {
            ajouter(anomalies, niveau(spo2 < 90, spo2 < 94),
                    TypeAnomalie.RESPIRATOIRE, "Désaturation : SpO2 " + spo2 + " %");
        }
        if (fr != null) {
            ajouter(anomalies, niveau(fr < 8 || fr >= 30, fr < 12 || fr > 20),
                    TypeAnomalie.RESPIRATOIRE, "Anomalie respiratoire : " + fr + " cycles/min");
        }
        if (anomalies.isEmpty()) {
            return Optional.empty();
        }
        Gravite gravite = Gravite.MODEREE;
        EnumSet<TypeAnomalie> types = EnumSet.noneOf(TypeAnomalie.class);
        List<String> motifs = new ArrayList<>();
        for (Anomalie anomalie : anomalies) {
            if (anomalie.gravite() == Gravite.CRITIQUE) {
                gravite = Gravite.CRITIQUE;
            }
            types.add(anomalie.type());
            motifs.add(anomalie.motif() + " (" + libelle(anomalie.gravite()) + ")");
        }
        return Optional.of(new Diagnostic(gravite, types, String.join(" ; ", motifs)));
    }

    private static Gravite niveau(boolean critique, boolean modere) {
        if (critique) {
            return Gravite.CRITIQUE;
        }
        return modere ? Gravite.MODEREE : null;
    }

    private static void ajouter(List<Anomalie> anomalies, Gravite gravite, TypeAnomalie type,
                                String motif) {
        if (gravite != null) {
            anomalies.add(new Anomalie(gravite, type, motif));
        }
    }

    private static String libelle(Gravite gravite) {
        return gravite == Gravite.CRITIQUE ? "critique" : "modérée";
    }

    private record Anomalie(Gravite gravite, TypeAnomalie type, String motif) { }
}
