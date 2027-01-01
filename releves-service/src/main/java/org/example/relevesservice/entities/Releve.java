package org.example.relevesservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Relevé bancaire d'un compte pour une période, produit par le job Spring Batch
@Entity
@Getter
@Setter
public class Releve {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String accountId;
    private String accountType;
    private Long customerId;
    private String customerName;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private double openingBalance;
    private double closingBalance;
    private double totalCredit;
    private double totalDebit;
    private int operationsCount;
    private LocalDateTime generatedAt;
    @Lob
    @JsonIgnore
    private String csvContent;
}
