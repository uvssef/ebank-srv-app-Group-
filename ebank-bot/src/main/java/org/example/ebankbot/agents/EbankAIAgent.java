package org.example.ebankbot.agents;

import org.example.ebankbot.security.Utilisateur;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class EbankAIAgent {
    private ChatClient chatClient;
    private BankMcpClient bank;

    public EbankAIAgent(ChatClient.Builder chatClient,
                        ChatMemory chatMemory,
                        BankMcpClient bank) {
        this.bank = bank;
        this.chatClient = chatClient
                .defaultSystem("""
                        Tu es l'assistant de l'application Ebank.
                        Tu réponds uniquement aux questions sur les clients et les comptes bancaires,
                        en utilisant le contexte et les outils fournis.
                        Un client ne peut consulter que son profil et ses propres comptes.
                        S'il demande ceux d'un autre, réponds que tu n'y as pas accès.
                        Tous les montants sont en dirhams (DH).
                        Tu ne peux ni créer ni consulter une demande de crédit toi-même.
                        Si l'utilisateur veut un crédit, dis-lui d'envoyer /credit au bot Telegram.
                        S'il veut suivre ses demandes, dis-lui d'envoyer /mesdemandes au bot Telegram.
                        Pour toute autre question, ou sans contexte, réponds : Je ne sais pas.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    public String chat(Prompt prompt, String conversationId, Utilisateur utilisateur) {
        return preparer(prompt, conversationId, utilisateur).call().content();
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId, Utilisateur utilisateur) {
        return preparer(prompt, conversationId, utilisateur).stream().content();
    }

    // L'historique est separe par utilisateur : connaitre le conversationId
    // d'un autre client ne permet pas de lire sa conversation.
    private ChatClient.ChatClientRequestSpec preparer(Prompt prompt, String conversationId, Utilisateur utilisateur) {
        String historique = utilisateur.role() + ":" + utilisateur.customerId() + ":" + conversationId;
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, historique))
                .toolCallbacks(outils(utilisateur));
    }

    // La vraie protection est ici, pas dans le prompt : le LLM n'a que ces outils
    ToolCallback[] outils(Utilisateur utilisateur) {
        return switch (utilisateur.role()) {
            case CONSEILLER -> bank.outilsConseiller();
            case CLIENT -> ToolCallbacks.from(new ClientTools(bank, utilisateur.customerId()));
            case INCONNU -> new ToolCallback[0];
        };
    }
}
