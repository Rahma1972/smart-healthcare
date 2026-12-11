package tn.enicarthage.health.portal.api;

import tn.enicarthage.health.portal.api.dto.AmbulanceDto;
import tn.enicarthage.health.portal.api.dto.ModificationAmbulance;
import tn.enicarthage.health.portal.api.dto.NouvelleAmbulance;
import tn.enicarthage.health.portal.api.dto.Uris;
import tn.enicarthage.health.portal.domain.DemandeAmbulance;
import tn.enicarthage.health.portal.service.AmbulanceService;
import tn.enicarthage.health.portal.service.Resultat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = Uris.AMBULANCES, produces = {
        MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Ambulances")
public class AmbulanceController {
    private final AmbulanceService service;

    public AmbulanceController(AmbulanceService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Demander une ambulance pour une alerte")
    @ApiResponse(responseCode = "201", description = "Demande créée")
    @ApiResponse(responseCode = "200", description = "Déjà demandée pour cette alerte")
    @ApiResponse(responseCode = "400", description = "Donnée incorrecte", content = {})
    @ApiResponse(responseCode = "409", description = "Alerte liée à un autre patient", content = {})
    public ResponseEntity<AmbulanceDto> demander(@Valid @RequestBody NouvelleAmbulance demande) {
        Resultat<DemandeAmbulance> resultat = service.demander(demande.patientId(),
                demande.alerteId(), demande.adresse(), demande.motif());
        AmbulanceDto dto = AmbulanceDto.de(resultat.ressource());
        if (!resultat.cree()) {
            return ResponseEntity.ok(dto);
        }
        return ResponseEntity.created(URI.create(dto.liens().self())).body(dto);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Suivre la demande")
    @ApiResponse(responseCode = "200", description = "Demande")
    @ApiResponse(responseCode = "404", description = "Demande inconnue", content = {})
    public AmbulanceDto lire(@PathVariable("id") Long id) {
        return AmbulanceDto.de(service.lire(id));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Faire avancer le statut")
    @ApiResponse(responseCode = "200", description = "Statut mis à jour")
    @ApiResponse(responseCode = "400", description = "Donnée incorrecte", content = {})
    @ApiResponse(responseCode = "404", description = "Demande inconnue", content = {})
    @ApiResponse(responseCode = "409", description = "Retour en arrière refusé", content = {})
    public AmbulanceDto modifier(@PathVariable("id") Long id,
                                 @Valid @RequestBody ModificationAmbulance demande) {
        return AmbulanceDto.de(service.changerStatut(id, demande.statut()));
    }
}
