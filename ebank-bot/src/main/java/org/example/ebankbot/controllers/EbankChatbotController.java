package org.example.ebankbot.controllers;

import org.example.ebankbot.agents.EbankAIAgent;
import org.example.ebankbot.security.Utilisateur;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.UUID;

@RestController
public class EbankChatbotController {
    private EbankAIAgent ebankAIAgent;

    public EbankChatbotController(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }
    @GetMapping(value = "/chat", produces = MediaType.TEXT_PLAIN_VALUE)
    public String chat(@RequestParam(name = "query", defaultValue = "Bonjour") String query,
                       @RequestParam(name = "conversationId", required = false) String conversationId,
                       Authentication authentication){
        return ebankAIAgent.chat(new Prompt(query), conversationIdOrNew(conversationId), Utilisateur.depuis(authentication));
    }
    @GetMapping(value = "/chat/stream", produces = "text/plain;charset=UTF-8")
    public Flux<String> chatStream(@RequestParam(name = "query", defaultValue = "Bonjour") String query,
                                   @RequestParam(name = "conversationId", required = false) String conversationId,
                       Authentication authentication){
        return ebankAIAgent.chatStream(new Prompt(query), conversationIdOrNew(conversationId), Utilisateur.depuis(authentication));
    }

    // sans identifiant, chaque requete est une nouvelle conversation
    private String conversationIdOrNew(String conversationId) {
        return conversationId == null || conversationId.isBlank()
                ? UUID.randomUUID().toString()
                : conversationId;
    }
}
