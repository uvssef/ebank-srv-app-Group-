package org.example.analyticsservice.model;

import org.example.analyticsservice.events.OperationEvent;

import java.util.ArrayList;
import java.util.List;

// Statistiques de toute la banque, et les 10 dernières opérations
public record GlobalStats(long totalOperations, long debitCount, long creditCount,
                          double totalDebit, double totalCredit, List<OperationEvent> lastOperations) {

    public static GlobalStats empty() {
        return new GlobalStats(0, 0, 0, 0, 0, List.of());
    }

    public GlobalStats add(OperationEvent event) {
        boolean debit = "DEBIT".equals(event.type());
        List<OperationEvent> last = new ArrayList<>();
        last.add(event);
        last.addAll(lastOperations.subList(0, Math.min(9, lastOperations.size())));
        return new GlobalStats(totalOperations + 1, debitCount + (debit ? 1 : 0), creditCount + (debit ? 0 : 1),
                totalDebit + (debit ? event.amount() : 0), totalCredit + (debit ? 0 : event.amount()), last);
    }
}
