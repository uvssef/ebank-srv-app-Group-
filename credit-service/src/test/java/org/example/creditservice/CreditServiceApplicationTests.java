package org.example.creditservice;

import com.jayway.jsonpath.JsonPath;
import org.example.creditservice.entities.LinkCode;
import org.example.creditservice.exceptions.ApiException;
import org.example.creditservice.mcp.CreditMcpTools;
import org.example.creditservice.repository.CreditRequestRepository;
import org.example.creditservice.repository.LinkCodeRepository;
import org.example.creditservice.repository.TelegramLinkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:credit-test"
})
@AutoConfigureMockMvc
class CreditServiceApplicationTests {
    // Remplace Keycloak pendant les tests : "CLIENT.1" devient un JWT avec le role CLIENT
    // et le customerId 1. Tout autre token est refuse.
    @TestConfiguration
    static class FauxKeycloak {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                if (!token.matches("(CLIENT|CONSEILLER)\\.\\d*")) throw new BadJwtException("token invalide");
                String[] parts = token.split("\\.");
                Jwt.Builder jwt = Jwt.withTokenValue(token).header("alg", "none").subject("test")
                        .claim("realm_access", Map.of("roles", List.of(parts[0])));
                if (parts.length > 1) jwt.claim("customerId", Long.valueOf(parts[1]));
                return jwt.build();
            };
        }
    }

    private static final String CREDIT = "{\"montant\": 50000, \"duree\": 24}";

    @Autowired MockMvc mvc;
    @Autowired CreditMcpTools mcpTools;
    @Autowired CreditRequestRepository creditRepository;
    @Autowired TelegramLinkRepository linkRepository;
    @Autowired LinkCodeRepository codeRepository;

    @BeforeEach
    void viderLaBase() {
        creditRepository.deleteAll();
        linkRepository.deleteAll();
        codeRepository.deleteAll();
    }

    private MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder request, long id) {
        return request.header("Authorization", "Bearer CLIENT." + id).contentType(MediaType.APPLICATION_JSON);
    }

    private MockHttpServletRequestBuilder conseiller(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer CONSEILLER.").contentType(MediaType.APPLICATION_JSON);
    }

    private String deposer(long customerId) throws Exception {
        String json = mvc.perform(client(post("/api/credits"), customerId).content(CREDIT))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.reference");
    }

    private String genererCode(long customerId) throws Exception {
        String json = mvc.perform(client(post("/api/telegram/code"), customerId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.code");
    }

    @Test
    void uneDemandeDeposeeEstEnAttenteAvecUneReference() throws Exception {
        mvc.perform(client(post("/api/credits"), 1).content(CREDIT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").isNotEmpty())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.canal").value("ANGULAR"))
                .andExpect(jsonPath("$.customerId").value(1));
    }

    @Test
    void unMontantOuUneDureeInvalideEstRefuse() throws Exception {
        mvc.perform(client(post("/api/credits"), 1).content("{\"montant\": -5, \"duree\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").isNotEmpty());
        assertEquals(0, creditRepository.count());
    }

    @Test
    void uneDemandeTraiteeGardeSaDecision() throws Exception {
        String reference = deposer(1);
        String url = "/api/credits/" + reference + "/decision";

        mvc.perform(conseiller(put(url)).content("{\"acceptee\": true, \"motif\": \" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(conseiller(put(url)).content("{\"acceptee\": true, \"motif\": \"Bon dossier\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTEE"));
        mvc.perform(conseiller(put(url)).content("{\"acceptee\": false, \"motif\": \"Changement\"}"))
                .andExpect(status().isConflict());
        mvc.perform(client(get("/api/credits/" + reference), 1))
                .andExpect(jsonPath("$.statut").value("ACCEPTEE"))
                .andExpect(jsonPath("$.motif").value("Bon dossier"));
    }

    @Test
    void lesDroitsSontVerifiesCoteServeur() throws Exception {
        String reference = deposer(1);
        mvc.perform(client(get("/api/credits/" + reference), 2)).andExpect(status().isForbidden());
        mvc.perform(client(get("/api/credits"), 1)).andExpect(status().isForbidden());
        mvc.perform(client(get("/api/credits/statistiques"), 1)).andExpect(status().isForbidden());
        mvc.perform(client(put("/api/credits/" + reference + "/decision"), 1)
                .content("{\"acceptee\": true, \"motif\": \"x\"}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/credits/mes-demandes")).andExpect(status().isUnauthorized());
        mvc.perform(client(get("/api/credits/mes-demandes"), 2)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void lesAnciensEnTetesNeDonnentPlusAucunDroit() throws Exception {
        mvc.perform(get("/api/credits").header("X-Role", "CONSEILLER")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/credits").header("Authorization", "Bearer faux")).andExpect(status().isUnauthorized());
        // un vrai client 1 qui ajoute de faux en-tetes reste le client 1
        deposer(2);
        mvc.perform(client(get("/api/credits/mes-demandes"), 1).header("X-Customer-Id", 2))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(client(get("/api/credits"), 1).header("X-Role", "CONSEILLER")).andExpect(status().isForbidden());
    }

    @Test
    void unClientSansCustomerIdEstRefuse() throws Exception {
        mvc.perform(get("/api/credits/mes-demandes").header("Authorization", "Bearer CLIENT."))
                .andExpect(status().isForbidden());
    }

    @Test
    void lesStatistiquesSuiventLesDecisionsEtLaPeriode() throws Exception {
        String acceptee = deposer(1);
        deposer(2);
        mvc.perform(conseiller(get("/api/credits/statistiques")))
                .andExpect(jsonPath("$.enAttente").value(2))
                .andExpect(jsonPath("$.delaiMoyenMinutes").isEmpty());

        var demande = creditRepository.findByReference(acceptee).orElseThrow();
        demande.setDateDepot(LocalDateTime.now().minusMinutes(30));
        creditRepository.save(demande);
        mvc.perform(conseiller(put("/api/credits/" + acceptee + "/decision"))
                .content("{\"acceptee\": true, \"motif\": \"Bon dossier\"}")).andExpect(status().isOk());

        String json = mvc.perform(conseiller(get("/api/credits/statistiques")))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.enAttente").value(1))
                .andExpect(jsonPath("$.acceptees").value(1))
                .andExpect(jsonPath("$.refusees").value(0))
                .andReturn().getResponse().getContentAsString();
        double delai = JsonPath.<Number>read(json, "$.delaiMoyenMinutes").doubleValue();
        assertEquals(30, delai, 1);

        mvc.perform(conseiller(get("/api/credits/statistiques")).param("debut", LocalDate.now().plusDays(1).toString()))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void leCodeTelegramEstAUsageUnique() throws Exception {
        String code = genererCode(1);
        mcpTools.associerCompteTelegram(100L, code);
        assertThrows(ApiException.class, () -> mcpTools.associerCompteTelegram(200L, code));
        mvc.perform(client(get("/api/telegram/association"), 1)).andExpect(jsonPath("$.associe").value(true));
    }

    @Test
    void unCodeExpireEstRefuse() {
        codeRepository.save(new LinkCode(1L, "ABCD2345", LocalDateTime.now().minusSeconds(1)));
        assertThrows(ApiException.class, () -> mcpTools.associerCompteTelegram(100L, "ABCD2345"));
    }

    @Test
    void onPeutRefaireLAssociation() throws Exception {
        mcpTools.associerCompteTelegram(100L, genererCode(1));
        // le meme client change de telephone
        mcpTools.associerCompteTelegram(200L, genererCode(1));
        assertThrows(ApiException.class, () -> mcpTools.clientAssocie(100L));
        assertEquals("1", mcpTools.clientAssocie(200L));
        // le meme telephone passe a un autre client
        mcpTools.associerCompteTelegram(200L, genererCode(2));
        assertEquals(1, linkRepository.count());
        assertEquals(2L, linkRepository.findById(200L).orElseThrow().getCustomerId());
    }

    @Test
    void unDepotTelegramApparaitDansLEspaceClientSansDoublon() throws Exception {
        assertThrows(ApiException.class,
                () -> mcpTools.deposerDemandeCredit(100L, new BigDecimal("8000"), 12, "cle-1"));

        mcpTools.associerCompteTelegram(100L, genererCode(1));
        String reference = mcpTools.deposerDemandeCredit(100L, new BigDecimal("8000"), 12, "cle-1");
        assertEquals(reference, mcpTools.deposerDemandeCredit(100L, new BigDecimal("8000"), 12, "cle-1"));

        mvc.perform(client(get("/api/credits/mes-demandes"), 1))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reference").value(reference))
                .andExpect(jsonPath("$[0].canal").value("TELEGRAM"));
    }

    @Test
    void mcpEstRefuseSansLaCle() throws Exception {
        mvc.perform(post("/mcp").servletPath("/mcp")).andExpect(status().isUnauthorized());
    }
}
