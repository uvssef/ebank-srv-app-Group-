package org.example.creditservice.security;

import org.example.creditservice.exceptions.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

// Identite de l'utilisateur connecte. Elle vient uniquement du JWT signe par Keycloak
// et deja verifie par Spring Security : le client ne peut pas la modifier.
@Component
public class CurrentUser {

    public boolean isConseiller() {
        return hasRole("CONSEILLER");
    }

    // Verifie que l'utilisateur est un client et retourne son identifiant
    public Long requireCustomerId() {
        if (!hasRole("CLIENT")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux clients");
        }
        if (authentication() instanceof JwtAuthenticationToken jwt
                && jwt.getTokenAttributes().get("customerId") instanceof Number customerId) {
            return customerId.longValue();
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Aucun client E-Bank n'est lié à ce compte");
    }

    public void requireConseiller() {
        if (!isConseiller()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux conseillers");
        }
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
