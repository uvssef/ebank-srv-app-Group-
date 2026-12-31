package org.example.ebankbot.credit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CreditConversationTest {
    private static final long CHAT = 100L;
    private CreditMcpClient client;
    private CreditConversation conversation;

    @BeforeEach
    void init() {
        client = mock(CreditMcpClient.class);
        conversation = new CreditConversation(client);
    }

    private Reponse envoyer(String message) {
        return conversation.traiterMessage(CHAT, message).orElseThrow();
    }

    private Reponse recapitulatif() {
        envoyer("/credit");
        envoyer("50 000 DH");
        return envoyer("24 mois");
    }

    private void verifierAucunDepot() {
        verify(client, never()).deposer(anyLong(), any(), anyInt(), any());
    }

    @Test
    void laConfirmationDeposeLaDemande() {
        when(client.deposer(eq(CHAT), eq(new BigDecimal("50000")), eq(24), any())).thenReturn("CR-2026-AAAA");
        Reponse recap = recapitulatif();
        assertNotNull(recap.cleConfirmation());
        assertTrue(recap.texte().contains("24 mois"));
        verifierAucunDepot();

        Reponse fin = conversation.traiterClic(CHAT, CreditConversation.CONFIRMER + recap.cleConfirmation());
        assertTrue(fin.texte().contains("CR-2026-AAAA"));

        // un deuxieme clic ne cree rien
        conversation.traiterClic(CHAT, CreditConversation.CONFIRMER + recap.cleConfirmation());
        verify(client, times(1)).deposer(anyLong(), any(), anyInt(), any());
    }

    @Test
    void sansConfirmationRienNEstDepose() {
        recapitulatif();
        // ecrire "oui" ne suffit pas : on reaffiche le recapitulatif
        assertNotNull(envoyer("oui").cleConfirmation());
        verifierAucunDepot();
    }

    @Test
    void annulerNeDeposeRien() {
        Reponse recap = recapitulatif();
        conversation.traiterClic(CHAT, CreditConversation.ANNULER + recap.cleConfirmation());
        conversation.traiterClic(CHAT, CreditConversation.CONFIRMER + recap.cleConfirmation());
        verifierAucunDepot();
    }

    @Test
    void unAncienBoutonNeConfirmePasUneNouvelleDemande() {
        Reponse ancien = recapitulatif();
        recapitulatif();
        conversation.traiterClic(CHAT, CreditConversation.CONFIRMER + ancien.cleConfirmation());
        verifierAucunDepot();
    }

    @Test
    void unePanneGardeLaDemandeAvecLaMemeCle() {
        when(client.deposer(anyLong(), any(), anyInt(), any()))
                .thenThrow(new IllegalStateException("panne")).thenReturn("CR-2026-BBBB");
        String cle = recapitulatif().cleConfirmation();
        Reponse panne = conversation.traiterClic(CHAT, CreditConversation.CONFIRMER + cle);
        assertTrue(panne.texte().contains("indisponible"));
        assertEquals(cle, panne.cleConfirmation());
        assertTrue(conversation.traiterClic(CHAT, CreditConversation.CONFIRMER + cle).texte().contains("CR-2026-BBBB"));
        verify(client, times(2)).deposer(CHAT, new BigDecimal("50000"), 24, cle);
    }

    @Test
    void lesValeursInvalidesSontRedemandees() {
        envoyer("/credit");
        for (String invalide : new String[]{"beaucoup", "-5", "0", "50.000"}) {
            assertTrue(envoyer(invalide).texte().contains("pas compris"), invalide);
        }
        envoyer("50000,50");
        for (String invalide : new String[]{"0", "361", "deux ans"}) {
            assertTrue(envoyer(invalide).texte().contains("entre 1 et 360"), invalide);
        }
    }

    @Test
    void ilFautUnCompteAssocie() {
        doThrow(new CreditRefuseException("non associé")).when(client).verifierAssociation(CHAT);
        assertEquals("non associé", envoyer("/credit").texte());
        assertTrue(conversation.traiterMessage(CHAT, "50000").isEmpty());
    }

    @Test
    void lesAutresMessagesVontALAgent() {
        assertTrue(conversation.traiterMessage(CHAT, "Liste des clients").isEmpty());
    }
}
