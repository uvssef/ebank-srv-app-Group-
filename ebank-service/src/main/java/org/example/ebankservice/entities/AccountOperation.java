package org.example.ebankservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Opération bancaire (débit ou crédit) sur un compte
@Entity
@Getter
@NoArgsConstructor
public class AccountOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDateTime operationDate;
    private double amount;
    @Enumerated(EnumType.STRING)
    private OperationType type;
    private String description;
    @ManyToOne
    @JsonIgnore
    private BankAccount bankAccount;

    public AccountOperation(LocalDateTime operationDate, double amount, OperationType type,
                            String description, BankAccount bankAccount) {
        this.operationDate = operationDate;
        this.amount = amount;
        this.type = type;
        this.description = description;
        this.bankAccount = bankAccount;
    }

    public String getAccountId() {
        return bankAccount != null ? bankAccount.getId() : null;
    }
}
