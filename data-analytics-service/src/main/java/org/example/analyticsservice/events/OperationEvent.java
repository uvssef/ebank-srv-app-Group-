package org.example.analyticsservice.events;

import java.time.LocalDateTime;

// Même format que l'événement publié par ebank-service
public record OperationEvent(
        Long operationId,
        String accountId,
        Long customerId,
        String type,          // DEBIT ou CREDIT
        double amount,
        double balanceAfter,
        String description,
        LocalDateTime date) {
}
