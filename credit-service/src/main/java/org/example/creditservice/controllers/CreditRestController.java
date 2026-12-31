package org.example.creditservice.controllers;

import jakarta.validation.Valid;
import org.example.creditservice.dto.CreditForm;
import org.example.creditservice.dto.CreditStatistics;
import org.example.creditservice.dto.DecisionForm;
import org.example.creditservice.entities.Channel;
import org.example.creditservice.entities.CreditRequest;
import org.example.creditservice.exceptions.ApiException;
import org.example.creditservice.security.CurrentUser;
import org.example.creditservice.services.CreditService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditRestController {
    private final CreditService creditService;
    private final CurrentUser currentUser;

    public CreditRestController(CreditService creditService, CurrentUser currentUser) {
        this.creditService = creditService;
        this.currentUser = currentUser;
    }

    // --- Client ---

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest deposer(@Valid @RequestBody CreditForm form) {
        return creditService.deposer(currentUser.requireCustomerId(), form, Channel.ANGULAR, null);
    }

    @GetMapping("/mes-demandes")
    public List<CreditRequest> mesDemandes() {
        return creditService.demandesDuClient(currentUser.requireCustomerId());
    }

    // --- Client (sa demande seulement) ou conseiller ---

    @GetMapping("/{reference}")
    public CreditRequest consulter(@PathVariable String reference) {
        if (currentUser.isConseiller()) {
            return creditService.trouver(reference);
        }
        Long customerId = currentUser.requireCustomerId();
        CreditRequest demande = creditService.trouver(reference);
        if (!demande.getCustomerId().equals(customerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cette demande appartient à un autre client");
        }
        return demande;
    }

    // --- Conseiller ---

    @GetMapping
    public List<CreditRequest> toutesLesDemandes() {
        currentUser.requireConseiller();
        return creditService.toutesLesDemandes();
    }

    @PutMapping("/{reference}/decision")
    public CreditRequest decider(@PathVariable String reference, @Valid @RequestBody DecisionForm form) {
        currentUser.requireConseiller();
        return creditService.decider(reference, form);
    }

    // Exemple : /api/credits/statistiques?debut=2026-12-01&fin=2026-12-31
    @GetMapping("/statistiques")
    public CreditStatistics statistiques(@RequestParam(required = false) LocalDate debut,
                                         @RequestParam(required = false) LocalDate fin) {
        currentUser.requireConseiller();
        return creditService.statistiques(debut, fin);
    }
}
