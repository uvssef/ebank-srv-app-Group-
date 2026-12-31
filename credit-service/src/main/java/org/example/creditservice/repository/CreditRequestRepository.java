package org.example.creditservice.repository;

import org.example.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {

    Optional<CreditRequest> findByReference(String reference);

    Optional<CreditRequest> findByCleDepot(String cleDepot);

    List<CreditRequest> findByCustomerIdOrderByDateDepotDesc(Long customerId);

    List<CreditRequest> findAllByOrderByDateDepotDesc();

    // debut inclus, fin exclue
    List<CreditRequest> findByDateDepotGreaterThanEqualAndDateDepotLessThan(LocalDateTime debut, LocalDateTime fin);
}
