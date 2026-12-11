package tn.enicarthage.health.portal.api;

import tn.enicarthage.health.portal.api.dto.CreneauDto;
import tn.enicarthage.health.portal.api.dto.Liste;
import tn.enicarthage.health.portal.api.dto.MedecinDto;
import tn.enicarthage.health.portal.api.dto.NouveauCreneau;
import tn.enicarthage.health.portal.api.dto.Uris;
import tn.enicarthage.health.portal.service.CreneauService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = Uris.BASE, produces = {
        MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Médecins et créneaux")
public class CreneauController {
    private final CreneauService service;

    public CreneauController(CreneauService service) {
        this.service = service;
    }

    @GetMapping("/medecins")
    @Operation(summary = "Lister les médecins")
    public Liste<MedecinDto> medecins() {
        return Liste.de(service.listerMedecins(), MedecinDto::de);
    }

    @GetMapping("/medecins/{id}")
    @Operation(summary = "Lire un médecin")
    @ApiResponse(responseCode = "200", description = "Médecin")
    @ApiResponse(responseCode = "404", description = "Médecin inconnu", content = {})
    public MedecinDto medecin(@PathVariable("id") String id) {
        return MedecinDto.de(service.lireMedecin(id));
    }

    @GetMapping("/creneaux")
    @Operation(summary = "Lister les créneaux disponibles")
    public Liste<CreneauDto> disponibles(
            @RequestParam(name = "medecinId", required = false) String medecinId,
            @RequestParam(name = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Liste.de(service.disponibles(medecinId, date), CreneauDto::de);
    }

    @GetMapping("/creneaux/{id}")
    @Operation(summary = "Lire un créneau")
    @ApiResponse(responseCode = "200", description = "Créneau")
    @ApiResponse(responseCode = "404", description = "Créneau inconnu", content = {})
    public CreneauDto creneau(@PathVariable("id") Long id) {
        return CreneauDto.de(service.lire(id));
    }

    @PostMapping("/creneaux")
    @Operation(summary = "Ouvrir un créneau")
    @ApiResponse(responseCode = "201", description = "Créneau créé")
    @ApiResponse(responseCode = "400", description = "Donnée incorrecte", content = {})
    @ApiResponse(responseCode = "409", description = "Chevauchement", content = {})
    public ResponseEntity<CreneauDto> ouvrir(@Valid @RequestBody NouveauCreneau demande) {
        CreneauDto cree = CreneauDto.de(service.ouvrir(
                demande.medecinId(), demande.debut(), demande.dureeMinutes()));
        return ResponseEntity.created(URI.create(cree.liens().self())).body(cree);
    }
}
