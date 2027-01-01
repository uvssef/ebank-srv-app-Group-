package org.example.relevesservice.controllers;

import org.example.relevesservice.batch.ReleveJobService;
import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.repository.ReleveRepository;
import org.example.relevesservice.security.CurrentUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/releves")
public class ReleveRestController {
    private final ReleveJobService jobService;
    private final ReleveRepository releveRepository;
    private final CurrentUser currentUser;

    public ReleveRestController(ReleveJobService jobService, ReleveRepository releveRepository, CurrentUser currentUser) {
        this.jobService = jobService;
        this.releveRepository = releveRepository;
        this.currentUser = currentUser;
    }

    // CONSEILLER : lance le job Spring Batch (par défaut : les 30 derniers jours)
    @PostMapping("/generate")
    public Map<String, Object> generate(@RequestParam(defaultValue = "30") int days) throws Exception {
        currentUser.requireConseiller();
        if (days < 1 || days > 366) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Période entre 1 et 366 jours");
        LocalDate end = LocalDate.now();
        return jobService.run(end.minusDays(days), end);
    }

    // CONSEILLER : tous les relevés / CLIENT : seulement les siens
    @GetMapping
    public List<Releve> list() {
        if (currentUser.isConseiller()) return releveRepository.findAllByOrderByGeneratedAtDesc();
        return releveRepository.findByCustomerIdOrderByGeneratedAtDesc(currentUser.requireCustomerId());
    }

    // Téléchargement du relevé en CSV (BOM UTF-8 pour que les accents s'affichent dans Excel)
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        Releve releve = releveRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Relevé introuvable"));
        if (!currentUser.isConseiller() && !Objects.equals(releve.getCustomerId(), currentUser.requireCustomerId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce relevé n'est pas le vôtre");
        byte[] body = ("﻿" + releve.getCsvContent()).getBytes(StandardCharsets.UTF_8);
        String filename = "releve-" + releve.getAccountId().substring(0, 8) + "-" + releve.getPeriodEnd() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }
}
