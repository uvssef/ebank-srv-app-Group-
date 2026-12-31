package org.example.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import org.example.ebankbot.agents.EbankAIAgent;
import org.example.ebankbot.credit.CreditConversation;
import org.example.ebankbot.credit.CreditMcpClient;
import org.example.ebankbot.credit.CreditRefuseException;
import org.example.ebankbot.credit.Reponse;
import org.example.ebankbot.security.Utilisateur;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Profile("telegram")
@Component
public class TelegramBot extends TelegramLongPollingBot {
    // Telegram refuse les messages de plus de 4096 caracteres
    private static final int MAX_LENGTH = 4096;

    @Value("${telegram.token}")
    private String telegramBotToken;
    @Value("${telegram.username}")
    private String telegramBotUsername;
    private EbankAIAgent aiAgent;
    private CreditConversation creditConversation;
    private CreditMcpClient creditClient;

    public TelegramBot(EbankAIAgent aiAgent, CreditConversation creditConversation, CreditMcpClient creditClient) {
        this.aiAgent = aiAgent;
        this.creditConversation = creditConversation;
        this.creditClient = creditClient;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        try {
            if (update.hasCallbackQuery()) {
                onButtonClicked(update.getCallbackQuery());
                return;
            }
            if (!update.hasMessage()) return;
            Message message = update.getMessage();
            Long chatId = message.getChatId();
            String query = message.hasText() ? message.getText() : message.getCaption();

            // Demande de credit : seulement en conversation privee, car dans un groupe
            // tous les membres partagent le meme chatId
            if (message.hasText() && message.isUserMessage()) {
                Optional<Reponse> reponse = creditConversation.traiterMessage(chatId, query);
                if (reponse.isPresent()) {
                    sendReponse(chatId, reponse.get());
                    return;
                }
            }

            // un groupe partage le meme chatId : on ne sait pas qui parle
            if (!message.isUserMessage()) return;
            Optional<Utilisateur> utilisateur = identifier(chatId);
            if (utilisateur.isEmpty()) return;

            List<Media> mediaList = new ArrayList<>();
            if (message.hasPhoto()) {
                // Telegram envoie la photo en plusieurs tailles, la derniere est la plus grande
                List<PhotoSize> photos = message.getPhoto();
                GetFile getFile = new GetFile(photos.get(photos.size() - 1).getFileId());
                File file = execute(getFile);
                mediaList.add(Media.builder()
                        .mimeType(MimeTypeUtils.IMAGE_JPEG)
                        .data(new UrlResource(file.getFileUrl(getBotToken())))
                        .build());
            }
            if (query == null && mediaList.isEmpty()) return;

            UserMessage userMessage = UserMessage.builder()
                    .text(query != null ? query : "Décris cette image")
                    .media(mediaList)
                    .build();
            sendTypingQuestion(chatId);
            String answer = aiAgent.chat(new Prompt(userMessage), "telegram-" + chatId, utilisateur.get());
            sendTextMessage(chatId, answer);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Le client est retrouve avec l'association verifiee. Vide si le bot a deja repondu.
    private Optional<Utilisateur> identifier(long chatId) throws TelegramApiException {
        try {
            return Optional.of(Utilisateur.client(creditClient.clientAssocie(chatId)));
        } catch (CreditRefuseException e) {
            sendTextMessage(chatId, e.getMessage()
                    + ".\nGénérez un code dans votre espace E-Bank, puis envoyez : /lier VOTRE_CODE");
        } catch (RuntimeException e) {
            sendTextMessage(chatId, "Le service est indisponible pour le moment. Réessayez dans quelques minutes.");
        }
        return Optional.empty();
    }

    // Clic sur Confirmer ou Annuler
    private void onButtonClicked(CallbackQuery click) throws TelegramApiException {
        // arrete l'animation du bouton
        execute(new AnswerCallbackQuery(click.getId()));
        if (click.getData() == null || !click.getData().startsWith("credit:")
                || click.getMessage() == null || !click.getMessage().isUserMessage()) return;

        long chatId = click.getMessage().getChatId();
        // retire les boutons pour eviter un deuxieme clic
        execute(EditMessageReplyMarkup.builder()
                .chatId(chatId)
                .messageId(click.getMessage().getMessageId())
                .build());
        sendReponse(chatId, creditConversation.traiterClic(chatId, click.getData()));
    }

    private void sendReponse(long chatId, Reponse reponse) throws TelegramApiException {
        if (reponse.cleConfirmation() == null) {
            sendTextMessage(chatId, reponse.texte());
            return;
        }
        SendMessage message = new SendMessage(String.valueOf(chatId), reponse.texte());
        message.setReplyMarkup(InlineKeyboardMarkup.builder()
                .keyboardRow(List.of(
                        button("✅ Confirmer", CreditConversation.CONFIRMER + reponse.cleConfirmation()),
                        button("❌ Annuler", CreditConversation.ANNULER + reponse.cleConfirmation())))
                .build());
        execute(message);
    }

    private InlineKeyboardButton button(String text, String data) {
        return InlineKeyboardButton.builder().text(text).callbackData(data).build();
    }

    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        for (int i = 0; i < text.length(); i += MAX_LENGTH) {
            String part = text.substring(i, Math.min(text.length(), i + MAX_LENGTH));
            execute(new SendMessage(String.valueOf(chatId), part));
        }
    }

    // affiche "en train d'ecrire..." pendant que le LLM prepare la reponse
    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}
