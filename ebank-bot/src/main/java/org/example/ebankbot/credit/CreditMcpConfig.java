package org.example.ebankbot.credit;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.ai.mcp.McpToolFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CreditMcpConfig {

    // Les outils de credit ne sont pas donnes au LLM : il pourrait deposer une demande
    // sans confirmation, ou utiliser le chatId d'un autre client.
    // C'est CreditMcpClient qui les appelle.
    @Bean
    McpToolFilter sansOutilsCredit() {
        return (connexion, tool) ->
                !CreditMcpClient.SERVER_NAME.equals(connexion.initializeResult().serverInfo().name());
    }

    // Envoie la cle attendue par credit-service, et seulement a lui
    @Bean
    McpSyncHttpClientRequestCustomizer cleCredit(
            @Value("${credit.mcp.key}") String key,
            @Value("${spring.ai.mcp.client.streamable-http.connections.credit.url}") String creditUrl) {
        return (request, method, uri, body, context) -> {
            if (uri.toString().startsWith(creditUrl)) {
                request.header("X-Mcp-Key", key);
            }
        };
    }
}
