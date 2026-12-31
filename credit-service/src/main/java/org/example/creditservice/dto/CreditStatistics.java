package org.example.creditservice.dto;

// delaiMoyenMinutes vaut null si aucune demande n'a encore ete traitee
public record CreditStatistics(
        long total,
        long enAttente,
        long acceptees,
        long refusees,
        Double delaiMoyenMinutes) {
}
