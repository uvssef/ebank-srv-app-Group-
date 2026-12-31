package org.example.ebankbot.agents;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.example.ebankbot.credit.CreditMcpClient;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

// Acces aux outils MCP de customer-service et ebank-service
@Component
public class BankMcpClient {
    private final ObjectProvider<List<McpSyncClient>> mcpClients;
    private final ObjectMapper objectMapper;
    // nom de l'outil -> serveur qui le fournit
    private final Map<String, McpSyncClient> serveurs = new ConcurrentHashMap<>();
    private volatile SyncMcpToolCallbackProvider outils;

    public BankMcpClient(ObjectProvider<List<McpSyncClient>> mcpClients, ObjectMapper objectMapper) {
        this.mcpClients = mcpClients;
        this.objectMapper = objectMapper;
    }

    // Outils complets, pour le conseiller seulement. Les outils de credit n'y sont pas :
    // le LLM pourrait deposer une demande sans confirmation.
    public ToolCallback[] outilsConseiller() {
        if (outils == null) {
            outils = SyncMcpToolCallbackProvider.builder()
                    .mcpClients(mcpClients.getIfAvailable(List::of))
                    .toolFilter((connexion, tool) -> !CreditMcpClient.SERVER_NAME
                            .equals(connexion.initializeResult().serverInfo().name()))
                    .build();
        }
        return outils.getToolCallbacks();
    }

    public Map<String, Object> client(long customerId) {
        return lire(appeler("findCustomerById", Map.of("id", customerId)), new TypeReference<>() {
        });
    }

    // ebank-service renvoie tous les comptes : le filtre est fait ici, avant le LLM
    public List<Map<String, Object>> comptes(long customerId) {
        List<Map<String, Object>> comptes = lire(appeler("getAllBankAccounts", Map.of()), new TypeReference<>() {
        });
        return comptes.stream()
                .filter(c -> c.get("customerId") instanceof Number id && id.longValue() == customerId)
                .toList();
    }

    private String appeler(String outil, Map<String, Object> arguments) {
        McpSyncClient serveur = serveurs.computeIfAbsent(outil, this::trouverServeur);
        McpSchema.CallToolResult resultat = serveur.callTool(new McpSchema.CallToolRequest(outil, arguments));
        String texte = resultat.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(contenu -> ((McpSchema.TextContent) contenu).text())
                .collect(Collectors.joining("\n"));
        if (Boolean.TRUE.equals(resultat.isError())) throw new IllegalStateException(texte);
        return texte;
    }

    private McpSyncClient trouverServeur(String outil) {
        return mcpClients.getIfAvailable(List::of).stream()
                .filter(serveur -> fournit(serveur, outil))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Outil MCP indisponible : " + outil));
    }

    private boolean fournit(McpSyncClient serveur, String outil) {
        try {
            return serveur.listTools().tools().stream().anyMatch(tool -> tool.name().equals(outil));
        } catch (RuntimeException e) {
            return false; // ce serveur est arrete : on essaie les autres
        }
    }

    private <T> T lire(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Réponse MCP illisible", e);
        }
    }
}
