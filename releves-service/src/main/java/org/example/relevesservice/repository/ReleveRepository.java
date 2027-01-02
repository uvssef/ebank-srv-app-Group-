package org.example.relevesservice.repository;

import org.example.relevesservice.entities.Releve;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReleveRepository extends JpaRepository<Releve, Long> {
    List<Releve> findAllByOrderByMoisDescAccountIdAsc();
    List<Releve> findByCustomerIdOrderByMoisDescAccountIdAsc(Long customerId);
    Optional<Releve> findByAccountIdAndMois(String accountId, String mois);
}
