package org.example.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class EbankAIAgent {
    private ChatClient chatClient;

    public EbankAIAgent(ChatClient.Builder chatClient,
                        ChatMemory chatMemory,
                        ToolCallbackProvider tools) {
        this.chatClient = chatClient
                .defaultSystem("""
                        Tu es l'assistant de l'application Ebank.
                        Tu réponds uniquement aux questions sur les clients et les comptes bancaires,
                        en utilisant le contexte et les outils fournis.
                        Tu ne peux ni créer ni consulter une demande de crédit toi-même.
                        Si l'utilisateur veut un crédit, dis-lui d'envoyer /credit au bot Telegram.
                        S'il veut suivre ses demandes, dis-lui d'envoyer /mesdemandes au bot Telegram.
                        Pour toute autre question, ou sans contexte, réponds : Je ne sais pas.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(tools)
                .build();
    }

    // conversationId : chaque conversation garde son propre historique
    public String chat(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call().content();
    }
    public Flux<String> chatStream(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream().content();
    }
}
