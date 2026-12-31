package org.example.creditservice.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

// Le customerId n'est pas dans le formulaire : il vient de l'identite connectee
public record CreditForm(
        @NotNull(message = "Le montant est obligatoire")
        @Positive(message = "Le montant doit être positif")
        @Digits(integer = 12, fraction = 2, message = "Le montant est invalide")
        BigDecimal montant,

        @NotNull(message = "La durée est obligatoire")
        @Min(value = 1, message = "La durée doit être d'au moins 1 mois")
        @Max(value = 360, message = "La durée ne peut pas dépasser 360 mois")
        Integer duree) {
}
