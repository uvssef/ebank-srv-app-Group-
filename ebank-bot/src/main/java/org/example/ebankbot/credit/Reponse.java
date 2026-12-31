package org.example.ebankbot.credit;

// Message a envoyer. Si cleConfirmation n'est pas null, on affiche les boutons Confirmer / Annuler.
public record Reponse(String texte, String cleConfirmation) {
    public Reponse(String texte) {
        this(texte, null);
    }
}
