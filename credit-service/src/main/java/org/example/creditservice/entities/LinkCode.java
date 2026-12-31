package org.example.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

// Code a usage unique : un seul code actif par client
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LinkCode {

    @Id
    private Long customerId;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private LocalDateTime expireLe;
}
