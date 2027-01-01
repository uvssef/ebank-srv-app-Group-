package org.example.relevesservice.model;

import java.time.LocalDateTime;

// Opération reçue de ebank-service
public record Operation(Long id, LocalDateTime operationDate, double amount, String type, String description) {
}
