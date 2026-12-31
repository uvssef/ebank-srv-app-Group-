package org.example.creditservice.dto;

import jakarta.validation.constraints.*;

public record DecisionForm(
        @NotNull(message = "Il faut indiquer si la demande est acceptée ou refusée")
        Boolean acceptee,

        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 255, message = "Le motif ne peut pas dépasser 255 caractères")
        String motif) {
}
