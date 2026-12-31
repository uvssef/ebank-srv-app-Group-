package org.example.ebankbot.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

// Personne qui parle au chatbot. customerId vient du JWT ou de l'association Telegram,
// jamais du texte de la conversation.
public record Utilisateur(Role role, Long customerId) {

    public enum Role { CLIENT, CONSEILLER, INCONNU }

    public static Utilisateur client(long customerId) {
        return new Utilisateur(Role.CLIENT, customerId);
    }

    public static Utilisateur conseiller() {
        return new Utilisateur(Role.CONSEILLER, null);
    }

    public static Utilisateur inconnu() {
        return new Utilisateur(Role.INCONNU, null);
    }

    public static Utilisateur depuis(Authentication authentication) {
        boolean conseiller = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CONSEILLER"));
        if (conseiller) return conseiller();
        boolean client = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"));
        if (client && authentication.getPrincipal() instanceof Jwt jwt
                && jwt.getClaims().get("customerId") instanceof Number id) {
            return client(id.longValue());
        }
        return inconnu();
    }
}
