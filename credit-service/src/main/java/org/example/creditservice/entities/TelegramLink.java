package org.example.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

// Association verifiee entre un compte Telegram et un client E-Bank
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelegramLink {

    @Id
    private Long chatId;

    @Column(nullable = false, unique = true)
    private Long customerId;

    @Column(nullable = false)
    private LocalDateTime dateAssociation;
}
