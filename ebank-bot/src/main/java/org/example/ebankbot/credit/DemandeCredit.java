package org.example.ebankbot.credit;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DemandeCredit(String reference, BigDecimal montant, int duree, String statut, String motif) {
}
