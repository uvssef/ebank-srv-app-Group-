package org.example.creditservice.controllers;

import org.example.creditservice.dto.LinkCodeResponse;
import org.example.creditservice.dto.LinkStatus;
import org.example.creditservice.security.CurrentUser;
import org.example.creditservice.services.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// Utilise par la page Angular "Associer mon compte Telegram"
@RestController
@RequestMapping("/api/telegram")
public class TelegramLinkRestController {
    private final TelegramLinkService linkService;
    private final CurrentUser currentUser;

    public TelegramLinkRestController(TelegramLinkService linkService, CurrentUser currentUser) {
        this.linkService = linkService;
        this.currentUser = currentUser;
    }

    @PostMapping("/code")
    public LinkCodeResponse genererCode() {
        return linkService.genererCode(currentUser.requireCustomerId());
    }

    @GetMapping("/association")
    public LinkStatus statut() {
        return linkService.statut(currentUser.requireCustomerId());
    }

    @DeleteMapping("/association")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dissocier() {
        linkService.dissocier(currentUser.requireCustomerId());
    }
}
