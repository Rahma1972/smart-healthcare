package tn.enicarthage.health.dashboard.domain;

public record Constante(String patientId, Integer frequenceCardiaque, Integer spo2,
                        Integer frequenceRespiratoire, boolean chute, String horodatage) {
}
