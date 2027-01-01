package org.example.gatewayservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String CLIENT = "CLIENT";
    private static final String CONSEILLER = "CONSEILLER";
    private static final String CREDITS = "/credit-service/api/credits";
    private static final String TELEGRAM = "/credit-service/api/telegram";
    private static final String RELEVES = "/releves-service/releves";

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                // pas de session ni de cookie : le JWT est envoye dans l'en-tete Authorization
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/actuator/health").permitAll()

                        // endpoints internes : jamais accessibles par la Gateway
                        .pathMatchers("/*/mcp/**", "/*/actuator/**").denyAll()

                        // clients et comptes : ces API renvoient les donnees de toute la banque
                        .pathMatchers("/customer-service/**", "/ebank-service/**").hasRole(CONSEILLER)

                        // credits : le client depose et suit ses demandes, le conseiller decide
                        .pathMatchers(HttpMethod.POST, CREDITS).hasRole(CLIENT)
                        .pathMatchers(HttpMethod.GET, CREDITS + "/mes-demandes").hasRole(CLIENT)
                        .pathMatchers(HttpMethod.GET, CREDITS, CREDITS + "/statistiques").hasRole(CONSEILLER)
                        .pathMatchers(HttpMethod.PUT, CREDITS + "/*/decision").hasRole(CONSEILLER)
                        // une seule demande : credit-service verifie que le client en est le proprietaire
                        .pathMatchers(HttpMethod.GET, CREDITS + "/*").hasAnyRole(CLIENT, CONSEILLER)

                        // association du compte Telegram
                        .pathMatchers(HttpMethod.POST, TELEGRAM + "/code").hasRole(CLIENT)
                        .pathMatchers(HttpMethod.GET, TELEGRAM + "/association").hasRole(CLIENT)
                        .pathMatchers(HttpMethod.DELETE, TELEGRAM + "/association").hasRole(CLIENT)

                        // statistiques en temps reel (Kafka) : toute la banque, donc conseiller
                        .pathMatchers(HttpMethod.GET, "/data-analytics-service/analytics/**").hasRole(CONSEILLER)

                        // releves (Spring Batch) : le conseiller lance le job, releves-service filtre par client
                        .pathMatchers(HttpMethod.POST, RELEVES + "/generate").hasRole(CONSEILLER)
                        .pathMatchers(HttpMethod.GET, RELEVES, RELEVES + "/*/download").hasAnyRole(CLIENT, CONSEILLER)

                        // chatbot
                        .pathMatchers(HttpMethod.GET, "/ebank-bot/chat", "/ebank-bot/chat/stream").authenticated()

                        // tout ce qui n'est pas liste est refuse : ajouter une regle pour chaque nouvelle API
                        .anyExchange().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                new ReactiveJwtAuthenticationConverterAdapter(jwtAuthenticationConverter()))))
                .build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
        return converter;
    }

    // Le navigateur envoie d'abord une requete OPTIONS sans token : le CORS doit y repondre avant la securite
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:4200"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
