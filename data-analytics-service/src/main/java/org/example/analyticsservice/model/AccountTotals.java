package org.example.analyticsservice.model;

import org.example.analyticsservice.events.OperationEvent;

// Totaux d'un compte (toute la période, ou une fenêtre d'un jour)
public record AccountTotals(String accountId, Long customerId, long debitCount, long creditCount,
                            double totalDebit, double totalCredit, double lastBalance) {

    public static AccountTotals empty() {
        return new AccountTotals(null, null, 0, 0, 0, 0, 0);
    }

    // agrégation Kafka Streams : ajoute une opération aux totaux
    public AccountTotals add(OperationEvent event) {
        boolean debit = "DEBIT".equals(event.type());
        return new AccountTotals(event.accountId(), event.customerId(),
                debitCount + (debit ? 1 : 0), creditCount + (debit ? 0 : 1),
                totalDebit + (debit ? event.amount() : 0), totalCredit + (debit ? 0 : event.amount()),
                event.balanceAfter());
    }

    // additionne deux totaux du même compte (plusieurs jours d'une période)
    public AccountTotals plus(AccountTotals other) {
        return new AccountTotals(other.accountId, other.customerId, debitCount + other.debitCount,
                creditCount + other.creditCount, totalDebit + other.totalDebit,
                totalCredit + other.totalCredit, other.lastBalance);
    }
}
