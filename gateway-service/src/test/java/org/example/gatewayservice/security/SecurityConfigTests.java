package org.example.gatewayservice.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

// Tests des acces interdits : ils tournent sans Keycloak, sans Eureka et sans les autres services
@SpringBootTest(properties = "eureka.client.enabled=false")
class SecurityConfigTests {

    @Autowired
    private ApplicationContext context;
    private WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToApplicationContext(context).apply(springSecurity()).configureClient().build();
    }

    // un JWT comme ceux de Keycloak, avec un seul role
    private WebTestClient as(String role) {
        return client.mutateWith(mockJwt()
                .jwt(jwt -> jwt.claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new KeycloakRoleConverter()));
    }

    @ParameterizedTest(name = "sans token : {0} {1} -> 401")
    @CsvSource({
            "GET, /customer-service/customers",
            "GET, /ebank-service/accounts",
            "POST, /credit-service/api/credits",
            "GET, /credit-service/api/credits/mes-demandes",
            "GET, /credit-service/api/credits/CR-2026-4F9A1C2B",
            "POST, /credit-service/api/telegram/code",
            "GET, /credit-service/api/telegram/association",
            "GET, /ebank-bot/chat",
            "GET, /data-analytics-service/analytics/stream",
            "GET, /releves-service/releves"
    })
    void sansTokenRetourne401(String method, String uri) {
        client.method(HttpMethod.valueOf(method)).uri(uri).exchange().expectStatus().isUnauthorized();
    }

    @ParameterizedTest(name = "{0} : {1} {2} -> 403")
    @CsvSource({
            "CLIENT, GET, /customer-service/customers",
            "CLIENT, GET, /ebank-service/accounts",
            "CLIENT, GET, /credit-service/api/credits",
            "CLIENT, GET, /credit-service/api/credits/statistiques",
            "CLIENT, PUT, /credit-service/api/credits/CR-2026-4F9A1C2B/decision",
            "CONSEILLER, POST, /credit-service/api/credits",
            "CONSEILLER, GET, /credit-service/api/credits/mes-demandes",
            "CONSEILLER, POST, /credit-service/api/telegram/code",
            "CONSEILLER, GET, /credit-service/api/telegram/association",
            "CONSEILLER, DELETE, /credit-service/api/telegram/association",
            "CONSEILLER, POST, /credit-service/mcp",
            "CONSEILLER, POST, /customer-service/mcp",
            "CONSEILLER, GET, /ebank-service/actuator/env",
            "CONSEILLER, GET, /service-inconnu/test",
            "CLIENT, GET, /data-analytics-service/analytics/stream",
            "CLIENT, POST, /ebank-service/accounts/abc/credit",
            "CLIENT, POST, /releves-service/releves/generate",
            "CONSEILLER, DELETE, /releves-service/releves/1"
    })
    void mauvaisRoleRetourne403(String role, String method, String uri) {
        as(role).method(HttpMethod.valueOf(method)).uri(uri).exchange().expectStatus().isForbidden();
    }

    // la securite laisse passer ; 404 car aucun service n'est enregistre pendant le test
    @ParameterizedTest(name = "{0} : {1} {2} -> autorise")
    @CsvSource({
            "CLIENT, POST, /credit-service/api/credits",
            "CLIENT, GET, /credit-service/api/credits/mes-demandes",
            "CLIENT, GET, /credit-service/api/credits/CR-2026-4F9A1C2B",
            "CLIENT, POST, /credit-service/api/telegram/code",
            "CLIENT, GET, /credit-service/api/telegram/association",
            "CLIENT, DELETE, /credit-service/api/telegram/association",
            "CLIENT, GET, /ebank-bot/chat",
            "CONSEILLER, GET, /credit-service/api/credits",
            "CONSEILLER, GET, /credit-service/api/credits/statistiques",
            "CONSEILLER, GET, /credit-service/api/credits/CR-2026-4F9A1C2B",
            "CONSEILLER, PUT, /credit-service/api/credits/CR-2026-4F9A1C2B/decision",
            "CONSEILLER, GET, /ebank-service/accounts",
            "CONSEILLER, POST, /ebank-service/accounts/abc/credit",
            "CONSEILLER, GET, /data-analytics-service/analytics/stream",
            "CONSEILLER, POST, /releves-service/releves/generate",
            "CONSEILLER, GET, /releves-service/releves",
            "CLIENT, GET, /releves-service/releves",
            "CLIENT, GET, /releves-service/releves/1/download"
    })
    void bonRoleEstAutorise(String role, String method, String uri) {
        as(role).method(HttpMethod.valueOf(method)).uri(uri).exchange().expectStatus().isNotFound();
    }

    @Test
    void requetePreflightAutoriseeSansToken() {
        client.options().uri("http://localhost:9999/credit-service/api/credits")
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:4200");
    }
}
