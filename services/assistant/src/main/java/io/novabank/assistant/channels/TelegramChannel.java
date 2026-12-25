package io.novabank.assistant.channels;

import io.novabank.assistant.ai.BankAssistantAgent;
import jakarta.annotation.PostConstruct;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class TelegramChannel extends TelegramLongPollingBot {

    private static final Logger logger = LoggerFactory.getLogger(TelegramChannel.class);
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("(\\d(?:[\\d\\s.,]*\\d)?)");
    private static final Pattern DURATION_PATTERN =
            Pattern.compile("(\\d+)\\s*(?:mois|months?)", Pattern.CASE_INSENSITIVE);

    @Value("${telegram.token}")
    private String telegramBotToken;

    @Value("${telegram.username:novabank_bot}")
    private String telegramUsername;

    private final BankAssistantAgent aiAgent;
    private final ToolCallbackProvider toolCallbacks;
    private final JsonMapper objectMapper;
    private final Map<Long, LoanSession> loanSessions = new ConcurrentHashMap<>();

    private static class LoanSession {
        String code;
        Long amount;
        Integer months;
        int step;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException exception) {
            throw new RuntimeException(exception);
        }
    }

    @Override
    public void onUpdateReceived(Update telegramRequest) {
        Long chatId = telegramRequest.hasMessage() ? telegramRequest.getMessage().getChatId() : null;
        try {
            if (!telegramRequest.hasMessage()) {
                return;
            }
            String messageText = telegramRequest.getMessage().getText();
            Long telegramUserId = telegramRequest.getMessage().getFrom().getId();
            if (messageText != null && handleLoanFlow(chatId, telegramUserId, messageText.trim())) {
                return;
            }
            List<PhotoSize> photos = telegramRequest.getMessage().getPhoto();
            List<Media> mediaList = new ArrayList<>();
            String caption = null;
            if (photos != null) {
                caption = telegramRequest.getMessage().getCaption();
                if (caption == null) {
                    caption = "What do you see in this image";
                }
                for (PhotoSize photo : photos) {
                    String fileId = photo.getFileId();
                    GetFile getFile = new GetFile();
                    getFile.setFileId(fileId);
                    File file = execute(getFile);
                    String filePath = file.getFilePath();
                    String textUrl = "https://api.telegram.org/file/bot" + getBotToken() + "/" + filePath;
                    URL fileUrl = new URL(textUrl);
                    mediaList.add(Media.builder()
                            .id(fileId)
                            .mimeType(MimeTypeUtils.IMAGE_PNG)
                            .data(new UrlResource(fileUrl))
                            .build());
                }
            }
            String query = messageText != null ? messageText : caption;
            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();
            sendTypingQuestion(chatId);
            String answer = aiAgent.chat(new Prompt(userMessage), chatId.toString());
            sendTextMessage(chatId, answer);
        } catch (Exception exception) {
            logger.error("Impossible de traiter la mise à jour Telegram", exception);
            if (chatId != null) {
                try {
                    sendTextMessage(chatId, "Je n'ai pas pu traiter votre message. Réessayez dans quelques instants.");
                } catch (TelegramApiException sendError) {
                    logger.error("Impossible d'envoyer le message d'erreur Telegram", sendError);
                }
            }
        }
    }

    private boolean handleLoanFlow(Long chatId, Long telegramUserId, String text) throws Exception {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.startsWith("/loan-status")) {
            sendTextMessage(chatId, callLoanTool("listTelegramLoans", Map.of("telegramUserId", telegramUserId)));
            return true;
        }
        LoanSession session = loanSessions.get(telegramUserId);
        if (lower.equals("/cancel")) {
            loanSessions.remove(telegramUserId);
            sendTextMessage(chatId, "Parcours annulé. Aucune demande n'a été créée.");
            return true;
        }
        if (lower.equals("/loan") || lower.startsWith("/loan ")) {
            session = new LoanSession();
            loanSessions.put(telegramUserId, session);
            String code = text.length() > 5 ? text.substring(5).trim() : "";
            if (!code.isBlank()) {
                pairTelegram(chatId, telegramUserId, session, code);
            } else if (isTelegramLinked(telegramUserId)) {
                session.step = 1;
                sendTextMessage(chatId, "Décrivez votre demande en MAD et en mois. Exemple : Je souhaite demander un crédit de 50 000 MAD sur 36 mois.");
            } else {
                session.step = 0;
                sendTextMessage(chatId, "Associez d'abord votre compte : générez un code dans votre espace NovaBank, puis envoyez /loan suivi du code.");
            }
            return true;
        }
        if (session == null && isCreditRequest(lower)) {
            if (!isTelegramLinked(telegramUserId)) {
                sendTextMessage(chatId, "Pour créer une demande, associez d'abord votre compte : générez un code dans NovaBank et envoyez /loan suivi du code.");
                return true;
            }
            session = new LoanSession();
            session.step = 1;
            loanSessions.put(telegramUserId, session);
        }
        if (session == null) {
            return false;
        }
        if (session.step == 0) {
            pairTelegram(chatId, telegramUserId, session, text.trim());
            return true;
        }
        if (session.step == 1) {
            return collectLoanDetails(chatId, session, text);
        }
        if (session.step == 2) {
            try {
                session.months = Integer.parseInt(text.replaceAll("\\D", ""));
                if (session.months < 1 || session.months > 360) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                sendTextMessage(chatId, "Indiquez une durée de 1 à 360 mois.");
                return true;
            }
            session.step = 3;
            sendLoanSummary(chatId, session);
            return true;
        }
        if (session.step == 3) {
            loanSessions.remove(telegramUserId);
            if (!lower.equals("oui") && !lower.equals("yes")) {
                sendTextMessage(chatId, "Demande annulée. Aucune demande n'a été créée.");
                return true;
            }
            String result = callLoanTool("createTelegramLoanRequest", Map.of(
                    "telegramUserId", telegramUserId,
                    "amount", session.amount,
                    "durationMonths", session.months,
                    "confirmed", true));
            sendTextMessage(chatId, result);
            return true;
        }
        return false;
    }

    private boolean collectLoanDetails(Long chatId, LoanSession session, String text) throws TelegramApiException {
        Matcher amountMatcher = AMOUNT_PATTERN.matcher(text);
        if (!amountMatcher.find()) {
            sendTextMessage(chatId, "Indiquez un montant en MAD, par exemple : Je souhaite demander 50 000 MAD sur 36 mois.");
            return true;
        }
        try {
            session.amount = Long.parseLong(amountMatcher.group().replaceAll("[\\s.,]", ""));
            if (session.amount < 100 || session.amount > 100_000_000) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            sendTextMessage(chatId, "Indiquez un montant entier compris entre 100 et 100 000 000 MAD.");
            return true;
        }
        Matcher durationMatcher = DURATION_PATTERN.matcher(text);
        if (durationMatcher.find()) {
            try {
                session.months = Integer.parseInt(durationMatcher.group(1));
                if (session.months < 1 || session.months > 360) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                sendTextMessage(chatId, "Indiquez une durée de 1 à 360 mois.");
                return true;
            }
            session.step = 3;
            sendLoanSummary(chatId, session);
        } else {
            session.step = 2;
            sendTextMessage(chatId, "Sur combien de mois souhaitez-vous rembourser ?");
        }
        return true;
    }

    private void sendLoanSummary(Long chatId, LoanSession session) throws TelegramApiException {
        sendTextMessage(chatId, "Récapitulatif : " + session.amount + " MAD, sur " + session.months
                + " mois. Répondez OUI pour confirmer ou NON pour annuler.");
    }

    private boolean isTelegramLinked(Long telegramUserId) throws Exception {
        return Boolean.parseBoolean(callLoanTool("hasTelegramLink", Map.of("telegramUserId", telegramUserId)).trim());
    }

    private boolean isCreditRequest(String text) {
        return (text.contains("crédit") || text.contains("credit") || text.contains("emprunt")
                || text.contains("prêt") || text.contains("pret") || text.contains("financement"))
                && (text.matches(".*\\d.*") || text.contains("demander"));
    }

    private void pairTelegram(Long chatId, Long telegramUserId, LoanSession session, String code) throws Exception {
        try {
            String result = callLoanTool("connectTelegramAccount", Map.of("linkCode", code, "telegramUserId", telegramUserId));
            session.code = code;
            session.step = 1;
            sendTextMessage(chatId, result + " Vous pouvez maintenant décrire votre demande en MAD, par exemple : Je souhaite demander un crédit de 50 000 MAD sur 36 mois.");
        } catch (Exception exception) {
            loanSessions.remove(telegramUserId);
            sendTextMessage(chatId, "Code invalide ou expiré. Générez un nouveau code dans le portail NovaBank, puis recommencez avec /loan.");
        }
    }

    private String callLoanTool(String suffix, Map<String, Object> arguments) throws Exception {
        for (ToolCallback callback : toolCallbacks.getToolCallbacks()) {
            if (callback.getToolDefinition().name().endsWith(suffix)) {
                return callback.call(objectMapper.writeValueAsString(arguments));
            }
        }
        throw new IllegalStateException("Outil MCP de prêt indisponible: " + suffix);
    }

    @Override
    public String getBotUsername() {
        return telegramUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }

    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}
