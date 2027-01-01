package org.example.relevesservice.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// Identité de l'utilisateur connecté, lue dans le JWT signé par Keycloak
@Component
public class CurrentUser {

    public boolean isConseiller() {
        return hasRole("CONSEILLER");
    }

    public void requireConseiller() {
        if (!isConseiller()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé aux conseillers");
    }

    // Identifiant du client connecté (attribut customerId de Keycloak)
    public Long requireCustomerId() {
        if (!hasRole("CLIENT")) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé aux clients");
        if (authentication() instanceof JwtAuthenticationToken jwt
                && jwt.getTokenAttributes().get("customerId") instanceof Number customerId) {
            return customerId.longValue();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Aucun client E-Bank n'est lié à ce compte");
    }

    private boolean hasRole(String role) {
        Authentication authentication = authentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    private Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
