package org.example.relevesservice.model;

// Client reçu de customer-service (via OpenFeign)
public record Customer(Long id, String name, String email) {
}
