package org.example.ebankbot.credit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Appelle les outils MCP de credit-service depuis le code, sans passer par le LLM
@Component
public class CreditMcpClient {
    public static final String SERVER_NAME = "credit-service";

    private final ObjectProvider<List<McpSyncClient>> mcpClients;
    private final ObjectMapper objectMapper;
    private volatile McpSyncClient creditClient;

    public CreditMcpClient(ObjectProvider<List<McpSyncClient>> mcpClients, ObjectMapper objectMapper) {
        this.mcpClients = mcpClients;
        this.objectMapper = objectMapper;
    }

    public void associer(long chatId, String code) {
        appeler("associerCompteTelegram", Map.of("chatId", chatId, "code", code));
    }

    // Retourne le customerId associe a ce compte Telegram, ou refuse s'il n'y en a pas
    public long clientAssocie(long chatId) {
        return Long.parseLong(appeler("clientAssocie", Map.of("chatId", chatId)));
    }

    // Retourne la reference de la demande
    public String deposer(long chatId, BigDecimal montant, int duree, String cleDepot) {
        return appeler("deposerDemandeCredit",
                Map.of("chatId", chatId, "montant", montant, "duree", duree, "cleDepot", cleDepot));
    }

    public List<DemandeCredit> mesDemandes(long chatId) {
        String json = appeler("consulterMesDemandes", Map.of("chatId", chatId));
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private String appeler(String outil, Map<String, Object> arguments) {
        McpSchema.CallToolResult resultat = client().callTool(new McpSchema.CallToolRequest(outil, arguments));
        String texte = resultat.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(contenu -> ((McpSchema.TextContent) contenu).text())
                .collect(Collectors.joining("\n"));
        if (Boolean.TRUE.equals(resultat.isError())) {
            throw new CreditRefuseException(texte);
        }
        return texte;
    }

    // On garde le client trouve : si credit-service redemarre, getServerInfo() devient null,
    // mais ce meme client se reconnecte tout seul a l'appel suivant.
    private McpSyncClient client() {
        if (creditClient == null) {
            creditClient = mcpClients.getIfAvailable(List::of).stream()
                    .filter(c -> c.getServerInfo() != null && SERVER_NAME.equals(c.getServerInfo().name()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("credit-service n'est pas connecté"));
        }
        return creditClient;
    }
}
