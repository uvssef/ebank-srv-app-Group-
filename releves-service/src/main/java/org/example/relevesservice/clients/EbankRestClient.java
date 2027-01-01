package org.example.relevesservice.clients;

import org.example.relevesservice.model.Account;
import org.example.relevesservice.model.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

// Lecture des comptes et des opérations depuis ebank-service (adresse trouvée dans Eureka)
@FeignClient(name = "EBANK-SERVICE")
public interface EbankRestClient {
    @GetMapping("/accounts")
    List<Account> getAccounts();

    @GetMapping("/accounts/{id}/operations")
    List<Operation> getOperations(@PathVariable String id);
}
