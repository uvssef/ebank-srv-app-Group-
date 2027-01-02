package org.example.relevesservice.batch;

import org.example.relevesservice.clients.CustomerRestClient;
import org.example.relevesservice.clients.EbankRestClient;
import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.model.Account;
import org.example.relevesservice.model.Customer;
import org.example.relevesservice.model.Operation;
import org.springframework.batch.item.ItemProcessor;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// PROCESSOR : transforme un compte en relevé du mois (opérations, soldes, totaux, CSV).
// Retourne null si le compte n'a aucune opération ce mois-ci : Spring Batch ignore alors ce compte.
public class ReleveItemProcessor implements ItemProcessor<Account, Releve> {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final EbankRestClient ebankRestClient;
    private final CustomerRestClient customerRestClient;
    private final YearMonth mois;
    private final LocalDate start;
    private final LocalDate end;
    // un client a plusieurs comptes : on ne demande son nom qu'une fois
    private final Map<Long, String> names = new HashMap<>();

    public ReleveItemProcessor(EbankRestClient ebankRestClient, CustomerRestClient customerRestClient,
                               YearMonth mois) {
        this.ebankRestClient = ebankRestClient;
        this.customerRestClient = customerRestClient;
        this.mois = mois;
        this.start = mois.atDay(1);
        this.end = mois.atEndOfMonth();
    }

    @Override
    public Releve process(Account account) {
        List<Operation> all = ebankRestClient.getOperations(account.id());
        LocalDateTime from = start.atStartOfDay();
        LocalDateTime to = end.plusDays(1).atStartOfDay();

        // solde de fin = solde actuel corrigé des opérations faites après la période
        double closing = account.balance();
        for (Operation op : all) {
            if (!op.operationDate().isBefore(to)) closing -= signed(op);
        }
        List<Operation> period = all.stream()
                .filter(op -> !op.operationDate().isBefore(from) && op.operationDate().isBefore(to))
                .toList();
        // pas d'opération ce mois-ci : pas de relevé (le compte est filtré)
        if (period.isEmpty()) return null;
        double credit = period.stream().filter(op -> "CREDIT".equals(op.type())).mapToDouble(Operation::amount).sum();
        double debit = period.stream().filter(op -> "DEBIT".equals(op.type())).mapToDouble(Operation::amount).sum();
        double opening = closing - credit + debit;
        String customerName = names.computeIfAbsent(account.customerId(), this::customerName);

        // contenu CSV (séparateur ; pour Excel en français)
        StringBuilder csv = new StringBuilder();
        csv.append("Relevé de compte;").append(account.id()).append('\n');
        csv.append("Client;").append(customerName).append('\n');
        csv.append("Mois;").append(mois).append(" (du ").append(start).append(" au ").append(end).append(")\n");
        csv.append("Solde initial;").append(format(opening)).append(";MAD\n\n");
        csv.append("Date;Description;Débit;Crédit\n");
        for (Operation op : period) {
            csv.append(op.operationDate().format(FMT)).append(';').append(op.description()).append(';')
               .append("DEBIT".equals(op.type()) ? format(op.amount()) : "").append(';')
               .append("CREDIT".equals(op.type()) ? format(op.amount()) : "").append('\n');
        }
        csv.append("\nTotal;;").append(format(debit)).append(';').append(format(credit)).append('\n');
        csv.append("Solde final;").append(format(closing)).append(";MAD\n");

        Releve releve = new Releve();
        releve.setAccountId(account.id());
        releve.setAccountType(account.type());
        releve.setCustomerId(account.customerId());
        releve.setCustomerName(customerName);
        releve.setMois(mois.toString());
        releve.setPeriodStart(start);
        releve.setPeriodEnd(end);
        releve.setOpeningBalance(opening);
        releve.setClosingBalance(closing);
        releve.setTotalCredit(credit);
        releve.setTotalDebit(debit);
        releve.setOperationsCount(period.size());
        releve.setGeneratedAt(LocalDateTime.now());
        releve.setCsvContent(csv.toString());
        return releve;
    }

    private String customerName(Long customerId) {
        try {
            Customer customer = customerRestClient.findCustomerById(customerId);
            if (customer != null && customer.name() != null) return customer.name();
        } catch (Exception ignored) {
            // customer-service indisponible : le relevé est quand même produit
        }
        return "Client " + customerId;
    }

    private static double signed(Operation op) {
        return "CREDIT".equals(op.type()) ? op.amount() : -op.amount();
    }

    private static String format(double v) {
        return String.format(Locale.FRANCE, "%.2f", v);
    }
}
