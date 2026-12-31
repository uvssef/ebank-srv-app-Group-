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
            "GET,  /customer-service/customers",
            "GET,  /ebank-service/accounts",
            "POST, /credit-service/credits",
            "GET,  /credit-service/credits/mes-demandes",
            "GET,  /ebank-bot/chat"
    })
    void sansTokenRetourne401(String method, String uri) {
        client.method(HttpMethod.valueOf(method)).uri(uri).exchange().expectStatus().isUnauthorized();
    }

    @ParameterizedTest(name = "{0} : {1} {2} -> 403")
    @CsvSource({
            "CLIENT,     GET,  /customer-service/customers",
            "CLIENT,     GET,  /ebank-service/accounts",
            "CLIENT,     GET,  /credit-service/credits",
            "CLIENT,     PUT,  /credit-service/credits/1/accepter",
            "CLIENT,     PUT,  /credit-service/credits/1/refuser",
            "CONSEILLER, POST, /credit-service/credits",
            "CONSEILLER, GET,  /credit-service/credits/mes-demandes",
            "CONSEILLER, POST, /ebank-bot/telegram/code",
            "CONSEILLER, POST, /customer-service/mcp",
            "CONSEILLER, GET,  /ebank-service/actuator/env",
            "CONSEILLER, GET,  /service-inconnu/test"
    })
    void mauvaisRoleRetourne403(String role, String method, String uri) {
        as(role).method(HttpMethod.valueOf(method)).uri(uri).exchange().expectStatus().isForbidden();
    }

    // la securite laisse passer ; 404 car aucun service n'est enregistre pendant le test
    @ParameterizedTest(name = "{0} : {1} {2} -> autorise")
    @CsvSource({
            "CLIENT,     POST, /credit-service/credits",
            "CLIENT,     GET,  /credit-service/credits/mes-demandes",
            "CLIENT,     POST, /ebank-bot/telegram/code",
            "CLIENT,     GET,  /ebank-bot/chat",
            "CONSEILLER, GET,  /credit-service/credits",
            "CONSEILLER, PUT,  /credit-service/credits/1/accepter",
            "CONSEILLER, GET,  /ebank-service/accounts"
    })
    void bonRoleEstAutorise(String role, String method, String uri) {
        as(role).method(HttpMethod.valueOf(method)).uri(uri).exchange().expectStatus().isNotFound();
    }

    @Test
    void requetePreflightAutoriseeSansToken() {
        client.options().uri("http://localhost:9999/credit-service/credits")
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:4200");
    }
}
