package org.example.creditservice.mcp;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.example.creditservice.dto.CreditForm;
import org.example.creditservice.entities.Channel;
import org.example.creditservice.entities.CreditRequest;
import org.example.creditservice.exceptions.ApiException;
import org.example.creditservice.services.CreditService;
import org.example.creditservice.services.TelegramLinkService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

// Aucun outil n'accepte de customerId : le client est retrouve
// a partir du chatId, grace a l'association verifiee.
@Component
public class CreditMcpTools {
    private final CreditService creditService;
    private final TelegramLinkService linkService;
    private final Validator validator;

    public CreditMcpTools(CreditService creditService, TelegramLinkService linkService, Validator validator) {
        this.creditService = creditService;
        this.linkService = linkService;
        this.validator = validator;
    }

    @McpTool(name = "associerCompteTelegram",
            description = "Associate a Telegram chat with the E-Bank customer who generated the one-time code")
    public String associerCompteTelegram(
            @McpToolParam(description = "The Telegram chat id") Long chatId,
            @McpToolParam(description = "The one-time code generated in the Angular application") String code) {
        linkService.associer(chatId, code);
        return "OK";
    }

    @McpTool(name = "verifierAssociation",
            description = "Check that a Telegram chat is associated with an E-Bank customer")
    public String verifierAssociation(
            @McpToolParam(description = "The Telegram chat id") Long chatId) {
        linkService.clientAssocie(chatId);
        return "OK";
    }

    @McpTool(name = "deposerDemandeCredit",
            description = "Submit a credit request, only after the customer explicitly confirmed it. Returns the reference")
    public String deposerDemandeCredit(
            @McpToolParam(description = "The Telegram chat id") Long chatId,
            @McpToolParam(description = "The amount") BigDecimal montant,
            @McpToolParam(description = "The duration in months") Integer duree,
            @McpToolParam(description = "Unique key of this confirmation, to avoid duplicates") String cleDepot) {
        Long customerId = linkService.clientAssocie(chatId);
        CreditForm form = new CreditForm(montant, duree);
        String erreurs = validator.validate(form).stream()
                .map(ConstraintViolation::getMessage)
                .sorted()
                .collect(Collectors.joining(". "));
        if (!erreurs.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, erreurs);
        }
        return creditService.deposer(customerId, form, Channel.TELEGRAM, cleDepot).getReference();
    }

    @McpTool(name = "consulterMesDemandes",
            description = "List the credit requests of the customer associated with a Telegram chat")
    public List<CreditRequest> consulterMesDemandes(
            @McpToolParam(description = "The Telegram chat id") Long chatId) {
        return creditService.demandesDuClient(linkService.clientAssocie(chatId));
    }
}
