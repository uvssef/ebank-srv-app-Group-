package org.example.relevesservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Relevé mensuel d'un compte, produit par le job Spring Batch.
// Un seul relevé par compte et par mois : la base refuse un doublon.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_releve_compte_mois", columnNames = {"accountId", "mois"}))
@Getter
@Setter
public class Releve {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String accountId;
    private String accountType;
    private Long customerId;
    // mois du relevé, au format 2026-12
    @Column(nullable = false, length = 7)
    private String mois;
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
