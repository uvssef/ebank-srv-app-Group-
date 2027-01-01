package org.example.relevesservice.repository;

import org.example.relevesservice.entities.Releve;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReleveRepository extends JpaRepository<Releve, Long> {
    List<Releve> findAllByOrderByGeneratedAtDesc();
    List<Releve> findByCustomerIdOrderByGeneratedAtDesc(Long customerId);
}
