package org.example.creditservice.services;

import org.example.creditservice.dto.CreditForm;
import org.example.creditservice.dto.CreditStatistics;
import org.example.creditservice.dto.DecisionForm;
import org.example.creditservice.entities.Channel;
import org.example.creditservice.entities.CreditRequest;
import org.example.creditservice.entities.CreditStatus;
import org.example.creditservice.exceptions.ApiException;
import org.example.creditservice.repository.CreditRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;

@Service
@Transactional
public class CreditService {
    private final CreditRequestRepository creditRepository;

    public CreditService(CreditRequestRepository creditRepository) {
        this.creditRepository = creditRepository;
    }

    // Utilise par les deux canaux. cleDepot est null pour Angular.
    public CreditRequest deposer(Long customerId, CreditForm form, Channel canal, String cleDepot) {
        if (cleDepot != null) {
            var existante = creditRepository.findByCleDepot(cleDepot);
            if (existante.isPresent()) {
                if (!existante.get().getCustomerId().equals(customerId)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Clé de dépôt déjà utilisée");
                }
                return existante.get();
            }
        }
        LocalDateTime maintenant = LocalDateTime.now();
        return creditRepository.save(CreditRequest.builder()
                .reference(nouvelleReference(maintenant))
                .customerId(customerId)
                .montant(form.montant())
                .duree(form.duree())
                .statut(CreditStatus.EN_ATTENTE)
                .canal(canal)
                .dateDepot(maintenant)
                .cleDepot(cleDepot)
                .build());
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> demandesDuClient(Long customerId) {
        return creditRepository.findByCustomerIdOrderByDateDepotDesc(customerId);
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> toutesLesDemandes() {
        return creditRepository.findAllByOrderByDateDepotDesc();
    }

    @Transactional(readOnly = true)
    public CreditRequest trouver(String reference) {
        return creditRepository.findByReference(reference)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    public CreditRequest decider(String reference, DecisionForm form) {
        CreditRequest demande = trouver(reference);
        if (demande.getStatut() != CreditStatus.EN_ATTENTE) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette demande est déjà traitée");
        }
        demande.setStatut(form.acceptee() ? CreditStatus.ACCEPTEE : CreditStatus.REFUSEE);
        demande.setMotif(form.motif().trim());
        demande.setDateDecision(LocalDateTime.now());
        return creditRepository.saveAndFlush(demande);
    }

    // Periode de depot, les deux jours sont inclus. Une date null veut dire "sans limite".
    @Transactional(readOnly = true)
    public CreditStatistics statistiques(LocalDate debut, LocalDate fin) {
        if (debut != null && fin != null && debut.isAfter(fin)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date de début doit précéder la date de fin");
        }
        LocalDate du = debut != null ? debut : LocalDate.of(1970, 1, 1);
        LocalDate au = fin != null ? fin : LocalDate.of(9998, 12, 31);
        List<CreditRequest> demandes = creditRepository
                .findByDateDepotGreaterThanEqualAndDateDepotLessThan(
                        du.atStartOfDay(), au.plusDays(1).atStartOfDay());

        OptionalDouble delaiMoyen = demandes.stream()
                .filter(d -> d.getDateDecision() != null)
                .mapToDouble(d -> Duration.between(d.getDateDepot(), d.getDateDecision()).toMillis() / 60000.0)
                .average();

        return new CreditStatistics(
                demandes.size(),
                compter(demandes, CreditStatus.EN_ATTENTE),
                compter(demandes, CreditStatus.ACCEPTEE),
                compter(demandes, CreditStatus.REFUSEE),
                delaiMoyen.isPresent() ? delaiMoyen.getAsDouble() : null);
    }

    private long compter(List<CreditRequest> demandes, CreditStatus statut) {
        return demandes.stream().filter(d -> d.getStatut() == statut).count();
    }

    // Exemple : CR-2026-4F9A1C2B
    private String nouvelleReference(LocalDateTime date) {
        return "CR-" + date.getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
