package org.example.ebankbot.credit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/*
 * Deroulement d'une demande de credit dans Telegram :
 *   /credit -> montant -> duree -> recapitulatif -> Confirmer ou Annuler
 *
 * Le brouillon reste ici, en memoire. Rien n'est envoye a credit-service avant
 * le clic sur Confirmer : un echange interrompu ne cree donc aucune demande.
 */
@Component
public class CreditConversation {
    public static final String CONFIRMER = "credit:confirmer:";
    public static final String ANNULER = "credit:annuler:";

    private static final Logger log = LoggerFactory.getLogger(CreditConversation.class);
    private static final Duration VALIDITE = Duration.ofMinutes(10);
    private static final String SERVICE_INDISPONIBLE =
            "Le service de crédit est indisponible pour le moment. Réessayez dans quelques minutes.";

    // montant puis duree sont null tant que le client ne les a pas donnes
    private record Brouillon(String cle, BigDecimal montant, Integer duree, Instant expireLe) {
    }

    private final Map<Long, Brouillon> brouillons = new ConcurrentHashMap<>();
    private final CreditMcpClient creditClient;

    public CreditConversation(CreditMcpClient creditClient) {
        this.creditClient = creditClient;
    }

    // Retourne une reponse vide si le message ne concerne pas le credit : l'agent IA s'en occupe
    public Optional<Reponse> traiterMessage(long chatId, String message) {
        String texte = message.trim();
        if (texte.startsWith("/")) {
            String[] mots = texte.split("\\s+", 2);
            // dans Telegram, une commande peut s'ecrire /credit@nom_du_bot
            String commande = mots[0].split("@")[0].toLowerCase();
            String argument = mots.length > 1 ? mots[1] : "";
            return switch (commande) {
                case "/lier" -> Optional.of(lier(chatId, argument));
                case "/credit" -> Optional.of(commencer(chatId));
                case "/mesdemandes" -> Optional.of(mesDemandes(chatId));
                case "/annuler" -> Optional.of(annuler(chatId));
                default -> Optional.empty();
            };
        }
        Brouillon brouillon = brouillonActif(chatId);
        if (brouillon == null) return Optional.empty();
        if (brouillon.montant() == null) return Optional.of(lireMontant(chatId, brouillon, texte));
        if (brouillon.duree() == null) return Optional.of(lireDuree(chatId, brouillon, texte));
        return Optional.of(recapitulatif(brouillon));
    }

    // Clic sur un bouton du recapitulatif
    public Reponse traiterClic(long chatId, String bouton) {
        Brouillon brouillon = brouillonActif(chatId);
        String cle = bouton.substring(bouton.lastIndexOf(':') + 1);
        // un ancien bouton ne doit pas confirmer une autre demande
        if (brouillon == null || brouillon.duree() == null || !brouillon.cle().equals(cle)) {
            return new Reponse("Cette demande n'est plus active. Envoyez /credit pour recommencer.");
        }
        if (bouton.startsWith(CONFIRMER)) return confirmer(chatId, brouillon);
        return annuler(chatId);
    }

    private Reponse lier(long chatId, String code) {
        if (code.isBlank()) {
            return new Reponse("Générez un code dans votre espace E-Bank, puis envoyez : /lier VOTRE_CODE");
        }
        return executer(() -> {
            creditClient.associer(chatId, code);
            brouillons.remove(chatId);
            return new Reponse("✅ Votre compte Telegram est associé à votre compte E-Bank.\n"
                    + "Envoyez /credit pour demander un crédit.");
        });
    }

    private Reponse commencer(long chatId) {
        return executer(() -> {
            creditClient.verifierAssociation(chatId);
            brouillons.put(chatId, new Brouillon(UUID.randomUUID().toString(), null, null, expiration()));
            return new Reponse("Quel montant souhaitez-vous emprunter, en dirhams ? (exemple : 50000)\n"
                    + "Envoyez /annuler pour arrêter.");
        });
    }

    private Reponse lireMontant(long chatId, Brouillon brouillon, String texte) {
        // accepte 50000, 50 000, 50000,50 et 50000 DH
        String nombre = texte.toLowerCase()
                .replaceAll("(dhs|dh|mad|dirhams?)$", "")
                .replaceAll("[\\s\\u00A0\\u202F]", "")
                .replace(',', '.');
        if (!nombre.matches("\\d{1,12}(\\.\\d{1,2})?") || new BigDecimal(nombre).signum() == 0) {
            return new Reponse("Je n'ai pas compris le montant. Écrivez seulement un nombre, par exemple : 50000");
        }
        brouillons.put(chatId, new Brouillon(brouillon.cle(), new BigDecimal(nombre), null, expiration()));
        return new Reponse("Sur combien de mois ? (de 1 à 360)");
    }

    private Reponse lireDuree(long chatId, Brouillon brouillon, String texte) {
        String nombre = texte.toLowerCase().replaceAll("\\s*mois$", "").trim();
        if (!nombre.matches("\\d{1,3}") || Integer.parseInt(nombre) < 1 || Integer.parseInt(nombre) > 360) {
            return new Reponse("La durée doit être un nombre de mois entre 1 et 360, par exemple : 24");
        }
        Brouillon complet = new Brouillon(
                brouillon.cle(), brouillon.montant(), Integer.valueOf(nombre), expiration());
        brouillons.put(chatId, complet);
        return recapitulatif(complet);
    }

    private Reponse recapitulatif(Brouillon brouillon) {
        return new Reponse("Récapitulatif de votre demande :\n"
                + "• Montant : " + formater(brouillon.montant()) + " DH\n"
                + "• Durée : " + brouillon.duree() + " mois\n\n"
                + "Confirmez-vous cette demande ?", brouillon.cle());
    }

    private Reponse confirmer(long chatId, Brouillon brouillon) {
        try {
            String reference = creditClient.deposer(
                    chatId, brouillon.montant(), brouillon.duree(), brouillon.cle());
            brouillons.remove(chatId, brouillon);
            return new Reponse("✅ Votre demande est enregistrée.\nRéférence : " + reference
                    + "\nStatut : En attente\n\nEnvoyez /mesdemandes pour la suivre.");
        } catch (CreditRefuseException e) {
            brouillons.remove(chatId, brouillon);
            return new Reponse(e.getMessage());
        } catch (RuntimeException e) {
            // On garde le brouillon et les boutons. Si la demande avait quand meme ete creee,
            // la meme cle evite un doublon au deuxieme clic.
            log.error("Dépôt impossible via MCP, clé {}", brouillon.cle(), e);
            return new Reponse(SERVICE_INDISPONIBLE + "\nVous pourrez cliquer de nouveau sur Confirmer.",
                    brouillon.cle());
        }
    }

    private Reponse annuler(long chatId) {
        return new Reponse(brouillons.remove(chatId) == null
                ? "Aucune demande en cours."
                : "Demande annulée. Rien n'a été envoyé.");
    }

    private Reponse mesDemandes(long chatId) {
        return executer(() -> {
            List<DemandeCredit> demandes = creditClient.mesDemandes(chatId);
            if (demandes.isEmpty()) {
                return new Reponse("Vous n'avez aucune demande. Envoyez /credit pour en déposer une.");
            }
            StringBuilder texte = new StringBuilder("Vos demandes de crédit :");
            for (DemandeCredit demande : demandes) {
                texte.append("\n\n").append(demande.reference())
                        .append("\n").append(formater(demande.montant())).append(" DH sur ")
                        .append(demande.duree()).append(" mois")
                        .append("\nStatut : ").append(libelle(demande.statut()));
                if (demande.motif() != null) texte.append("\nMotif : ").append(demande.motif());
            }
            return new Reponse(texte.toString());
        });
    }

    private Reponse executer(java.util.function.Supplier<Reponse> action) {
        try {
            return action.get();
        } catch (CreditRefuseException e) {
            return new Reponse(e.getMessage());
        } catch (RuntimeException e) {
            log.error("Appel MCP impossible", e);
            return new Reponse(SERVICE_INDISPONIBLE);
        }
    }

    private Brouillon brouillonActif(long chatId) {
        Brouillon brouillon = brouillons.get(chatId);
        if (brouillon != null && brouillon.expireLe().isBefore(Instant.now())) {
            brouillons.remove(chatId, brouillon);
            return null;
        }
        return brouillon;
    }

    private Instant expiration() {
        return Instant.now().plus(VALIDITE);
    }

    private String formater(BigDecimal montant) {
        return NumberFormat.getNumberInstance(Locale.FRANCE).format(montant);
    }

    private String libelle(String statut) {
        return switch (statut) {
            case "ACCEPTEE" -> "Acceptée";
            case "REFUSEE" -> "Refusée";
            default -> "En attente";
        };
    }
}
