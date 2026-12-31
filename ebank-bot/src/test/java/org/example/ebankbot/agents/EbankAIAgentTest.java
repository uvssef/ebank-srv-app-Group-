package org.example.ebankbot.agents;

import org.example.ebankbot.security.Utilisateur;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EbankAIAgentTest {
    private final BankMcpClient bank = mock(BankMcpClient.class);
    private final EbankAIAgent agent = new EbankAIAgent(
            ChatClient.builder(mock(ChatModel.class)), MessageWindowChatMemory.builder().build(), bank);

    @Test
    void unClientNAQueSesOutilsSansParametre() {
        ToolCallback[] outils = agent.outils(Utilisateur.client(1));
        Set<String> noms = Arrays.stream(outils).map(o -> o.getToolDefinition().name()).collect(Collectors.toSet());
        assertEquals(Set.of("monProfil", "mesComptes"), noms);

        // meme si le LLM essaie d'ajouter un customerId, c'est le client 1 qui est lu
        when(bank.comptes(1)).thenReturn(List.of(Map.of("id", "compte-client-1")));
        ToolCallback mesComptes = Arrays.stream(outils)
                .filter(o -> o.getToolDefinition().name().equals("mesComptes")).findFirst().orElseThrow();
        assertTrue(mesComptes.call("{\"customerId\": 2}").contains("compte-client-1"));
        verify(bank, never()).comptes(2);
        verify(bank, never()).outilsConseiller();
    }

    @Test
    void unInconnuNAAucunOutil() {
        assertEquals(0, agent.outils(Utilisateur.inconnu()).length);
        verifyNoInteractions(bank);
    }
}
