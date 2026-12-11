package tn.enicarthage.health.portal.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"medecin_id", "debut"}))
public class Creneau {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private Medecin medecin;

    private LocalDateTime debut;
    private int dureeMinutes;
    private boolean disponible = true;

    /** Verrou optimiste : deux réservations simultanées ne peuvent pas réussir toutes les deux. */
    @Version
    private long version;

    protected Creneau() { }

    public Creneau(Medecin medecin, LocalDateTime debut, int dureeMinutes) {
        this.medecin = medecin;
        this.debut = debut;
        this.dureeMinutes = dureeMinutes;
    }

    public void reserver() { this.disponible = false; }
    public void liberer() { this.disponible = true; }

    public LocalDateTime fin() { return debut.plusMinutes(dureeMinutes); }

    public Long getId() { return id; }
    public Medecin getMedecin() { return medecin; }
    public LocalDateTime getDebut() { return debut; }
    public int getDureeMinutes() { return dureeMinutes; }
    public boolean isDisponible() { return disponible; }
}
