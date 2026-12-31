package org.example.creditservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonIgnore
    private Long id;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal montant;

    // duree en mois
    @Column(nullable = false)
    private Integer duree;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus statut;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel canal;

    // motif de la decision du conseiller
    private String motif;

    @Column(nullable = false)
    private LocalDateTime dateDepot;

    private LocalDateTime dateDecision;

    // Un depot Telegram envoye deux fois avec la meme cle ne cree qu'une demande
    @Column(unique = true)
    @JsonIgnore
    private String cleDepot;

    // Verrou optimiste : deux conseillers ne peuvent pas traiter la demande en meme temps
    @Version
    @JsonIgnore
    private Long version;
}
