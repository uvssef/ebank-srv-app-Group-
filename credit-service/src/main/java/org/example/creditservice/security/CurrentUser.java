package org.example.creditservice.security;

import jakarta.servlet.http.HttpServletRequest;
import org.example.creditservice.exceptions.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/*
 * Identite de l'utilisateur connecte.
 *
 * PROVISOIRE : en attendant Keycloak, l'identite vient des en-tetes X-Role et X-Customer-Id.
 * N'importe qui peut les ecrire : cette classe n'est PAS une securite.
 * A l'etape 8, seule cette classe change : le role et le customerId viendront du JWT.
 */
@Component
public class CurrentUser {
    public static final String ROLE_HEADER = "X-Role";
    public static final String CUSTOMER_HEADER = "X-Customer-Id";

    private final HttpServletRequest request;

    public CurrentUser(HttpServletRequest request) {
        this.request = request;
    }

    public boolean isConseiller() {
        return "CONSEILLER".equals(role());
    }

    // Verifie que l'utilisateur est un client et retourne son identifiant
    public Long requireCustomerId() {
        if (!"CLIENT".equals(role())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux clients");
        }
        try {
            return Long.valueOf(request.getHeader(CUSTOMER_HEADER));
        } catch (NumberFormatException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Client non identifié");
        }
    }

    public void requireConseiller() {
        if (!isConseiller()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux conseillers");
        }
    }

    private String role() {
        String role = request.getHeader(ROLE_HEADER);
        if (role == null || role.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Utilisateur non connecté");
        }
        return role;
    }
}
