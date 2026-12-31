package org.example.creditservice.dto;

import java.time.LocalDateTime;

public record LinkCodeResponse(String code, LocalDateTime expireLe) {
}
