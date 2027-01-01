package org.example.ebankservice.controllers;

import org.example.ebankservice.entities.AccountOperation;
import org.example.ebankservice.services.OperationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// API des opérations : chaque débit / crédit publie un événement Kafka
@RestController
@RequestMapping("/accounts")
public class OperationRestController {
    private final OperationService operationService;

    public OperationRestController(OperationService operationService) {
        this.operationService = operationService;
    }

    public record OperationRequest(double amount, String description) {}
    public record TransferRequest(String toAccountId, double amount) {}

    @PostMapping("/{id}/debit")
    public AccountOperation debit(@PathVariable String id, @RequestBody OperationRequest req) {
        return operationService.debit(id, req.amount(), req.description() != null ? req.description() : "Retrait");
    }

    @PostMapping("/{id}/credit")
    public AccountOperation credit(@PathVariable String id, @RequestBody OperationRequest req) {
        return operationService.credit(id, req.amount(), req.description() != null ? req.description() : "Versement");
    }

    @PostMapping("/{id}/transfer")
    public void transfer(@PathVariable String id, @RequestBody TransferRequest req) {
        operationService.transfer(id, req.toAccountId(), req.amount());
    }

    @GetMapping("/{id}/operations")
    public List<AccountOperation> operations(@PathVariable String id) {
        return operationService.history(id);
    }
}
