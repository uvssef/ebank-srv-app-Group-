package org.example.creditservice.services;

import org.example.creditservice.dto.LinkCodeResponse;
import org.example.creditservice.dto.LinkStatus;
import org.example.creditservice.entities.LinkCode;
import org.example.creditservice.entities.TelegramLink;
import org.example.creditservice.exceptions.ApiException;
import org.example.creditservice.repository.LinkCodeRepository;
import org.example.creditservice.repository.TelegramLinkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
@Transactional
public class TelegramLinkService {
    // sans 0, O, 1, I et L, faciles a confondre
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;

    private final SecureRandom random = new SecureRandom();
    private final LinkCodeRepository codeRepository;
    private final TelegramLinkRepository linkRepository;
    private final Duration validite;

    public TelegramLinkService(LinkCodeRepository codeRepository,
                               TelegramLinkRepository linkRepository,
                               @Value("${credit.telegram.code-validity}") Duration validite) {
        this.codeRepository = codeRepository;
        this.linkRepository = linkRepository;
        this.validite = validite;
    }

    // Appele depuis la session Angular. Un nouveau code remplace l'ancien.
    public LinkCodeResponse genererCode(Long customerId) {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        LocalDateTime expireLe = LocalDateTime.now().plus(validite);
        codeRepository.save(new LinkCode(customerId, code.toString(), expireLe));
        return new LinkCodeResponse(code.toString(), expireLe);
    }

    // Appele par le bot avec /lier CODE
    public void associer(Long chatId, String code) {
        LinkCode linkCode = codeRepository.findByCode(code == null ? "" : code.trim().toUpperCase())
                .filter(c -> c.getExpireLe().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Code invalide ou expiré"));

        // usage unique
        codeRepository.delete(linkCode);
        // un client n'a qu'un seul compte Telegram associe
        linkRepository.findByCustomerId(linkCode.getCustomerId()).ifPresent(linkRepository::delete);
        linkRepository.flush();
        linkRepository.save(new TelegramLink(chatId, linkCode.getCustomerId(), LocalDateTime.now()));
    }

    @Transactional(readOnly = true)
    public Long clientAssocie(Long chatId) {
        return linkRepository.findById(chatId)
                .map(TelegramLink::getCustomerId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN,
                        "Votre compte Telegram n'est pas associé à un client E-Bank"));
    }

    @Transactional(readOnly = true)
    public LinkStatus statut(Long customerId) {
        return linkRepository.findByCustomerId(customerId)
                .map(link -> new LinkStatus(true, link.getDateAssociation()))
                .orElse(new LinkStatus(false, null));
    }

    public void dissocier(Long customerId) {
        linkRepository.findByCustomerId(customerId).ifPresent(linkRepository::delete);
    }
}
