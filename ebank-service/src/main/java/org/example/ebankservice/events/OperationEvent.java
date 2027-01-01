package org.example.ebankservice.events;

import java.time.LocalDateTime;

// Message publié dans le topic Kafka "operations-topic" après chaque opération
public record OperationEvent(
        Long operationId,
        String accountId,
        Long customerId,
        String type,          // DEBIT ou CREDIT
        double amount,
        double balanceAfter,  // solde après l'opération
        String description,
        LocalDateTime date) {
}
