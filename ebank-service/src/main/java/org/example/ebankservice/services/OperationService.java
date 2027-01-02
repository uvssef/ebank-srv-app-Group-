package org.example.ebankservice.services;

import org.example.ebankservice.entities.AccountOperation;
import org.example.ebankservice.entities.BankAccount;
import org.example.ebankservice.entities.OperationType;
import org.example.ebankservice.events.OperationEvent;
import org.example.ebankservice.repository.AccountOperationRepository;
import org.example.ebankservice.repository.BankAccountRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

// Débit, crédit et virement : chaque opération enregistrée produit un événement Kafka
@Service
public class OperationService {
    private final BankAccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private final ApplicationEventPublisher publisher;

    public OperationService(BankAccountRepository accountRepository, AccountOperationRepository operationRepository,
                            ApplicationEventPublisher publisher) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.publisher = publisher;
    }

    @Transactional
    public AccountOperation debit(String accountId, double amount, String description) {
        BankAccount account = findAccount(accountId);
        checkAmount(amount);
        if (account.getBalance() < amount)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solde insuffisant");
        account.setBalance(account.getBalance() - amount);
        return save(account, amount, OperationType.DEBIT, description);
    }

    @Transactional
    public AccountOperation credit(String accountId, double amount, String description) {
        BankAccount account = findAccount(accountId);
        checkAmount(amount);
        account.setBalance(account.getBalance() + amount);
        return save(account, amount, OperationType.CREDIT, description);
    }

    // Virement = débit du compte source + crédit du compte destination
    @Transactional
    public void transfer(String fromId, String toId, double amount) {
        debit(fromId, amount, "Virement vers " + toId);
        credit(toId, amount, "Virement de " + fromId);
    }

    public List<AccountOperation> history(String accountId) {
        findAccount(accountId);
        return operationRepository.findByBankAccountIdOrderByOperationDateAsc(accountId);
    }

    private AccountOperation save(BankAccount account, double amount, OperationType type, String description) {
        accountRepository.save(account);
        AccountOperation op = operationRepository.save(
                new AccountOperation(LocalDateTime.now(), amount, type, description, account));
        // événement Spring : il n'est envoyé à Kafka qu'après le commit (OperationEventPublisher)
        publisher.publishEvent(new OperationEvent(op.getId(), account.getId(), account.getCustomerId(),
                type.name(), amount, account.getBalance(), description, op.getOperationDate()));
        return op;
    }

    private BankAccount findAccount(String accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable : " + accountId));
    }

    private void checkAmount(double amount) {
        if (amount <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être positif");
    }
}
