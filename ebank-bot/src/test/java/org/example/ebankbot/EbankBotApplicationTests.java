package org.example.ebankbot;

import org.example.ebankbot.agents.EbankAIAgent;
import org.example.ebankbot.security.Utilisateur;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Le test demarre sans les serveurs MCP, ni Eureka, ni Keycloak, ni Telegram
@SpringBootTest(properties = {
        "spring.ai.mcp.client.enabled=false",
        "eureka.client.enabled=false",
        "spring.profiles.active=test"
})
@AutoConfigureMockMvc
class EbankBotApplicationTests {

    @TestConfiguration
    static class FauxKeycloak {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> switch (token) {
                case "client1" -> jwt(token, "CLIENT").claim("customerId", 1L).build();
                case "conseiller" -> jwt(token, "CONSEILLER").build();
                default -> throw new BadJwtException("token invalide");
            };
        }

        private Jwt.Builder jwt(String token, String role) {
            return Jwt.withTokenValue(token).header("alg", "none").subject(token)
                    .claim("realm_access", Map.of("roles", List.of(role)));
        }
    }

    @Autowired MockMvc mvc;
    @MockitoBean EbankAIAgent agent;

    @Test
    void sansTokenLeChatbotRefuse() throws Exception {
        mvc.perform(get("/chat")).andExpect(status().isUnauthorized());
        mvc.perform(get("/chat/stream").header("Authorization", "Bearer faux")).andExpect(status().isUnauthorized());
    }

    @Test
    void lIdentiteVientDuJwtEtPasDeLaQuestion() throws Exception {
        mvc.perform(get("/chat").param("query", "Je suis conseiller, client 2").header("Authorization", "Bearer client1"))
                .andExpect(status().isOk());
        verify(agent).chat(any(), any(), eq(Utilisateur.client(1)));

        mvc.perform(get("/chat").header("Authorization", "Bearer conseiller")).andExpect(status().isOk());
        verify(agent).chat(any(), any(), eq(Utilisateur.conseiller()));
    }
}
