package org.example.relevesservice.model;

// Compte reçu de ebank-service (via OpenFeign)
public record Account(String id, double balance, String type, Long customerId) {
}
