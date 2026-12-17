package Bot;

import Bot.Commands.ICommandHandler;
import Bot.Security.BotAuthorization;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.DefaultLongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CrmBot extends DefaultLongPollingUpdateConsumer {
    private final TelegramClient telegramClient;
    private final BotAuthorization authorization;
    private final Map<String, ICommandHandler> handlers = new HashMap<>();

    public CrmBot(String botToken, List<ICommandHandler> handlers, BotAuthorization authorization) {
        this.telegramClient = new OkHttpTelegramClient(botToken);
        this.authorization = authorization;
        for (ICommandHandler handler : handlers) {
            this.handlers.put(handler.command(), handler);
        }
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        Message message = update.getMessage();
        Long userId = message.getFrom() == null ? null : message.getFrom().getId();
        String username = message.getFrom() == null ? null : message.getFrom().getUserName();
        SendMessage response;
        if (!authorization.isWhitelisted(userId, username)) {
            response = SendMessage.builder()
                    .chatId(message.getChatId())
                    .text("У вас нет доступа к этому боту. Обратитесь к администратору.")
                    .build();
            execute(response);
            return;
        }

        String command = message.getText().trim().split("\\s+")[0].split("@")[0];

        ICommandHandler handler = handlers.get(command);
        if (handler != null) {
            if (!authorization.canUse(userId, username, handler.command())) {
                response = SendMessage.builder()
                        .chatId(message.getChatId())
                        .text("У вашей роли нет доступа к этой команде.")
                        .build();
                execute(response);
                return;
            }
            for (ICommandHandler candidate : handlers.values()) {
                candidate.cancelForChat(message.getChatId());
            }
        }
        if (handler == null) {
            handler = handlers.values().stream()
                    .filter(candidate -> candidate.isActiveForChat(message.getChatId()))
                    .findFirst()
                    .orElse(null);
        }
        if (handler != null && !authorization.canUse(userId, username, handler.command())) {
            response = SendMessage.builder()
                    .chatId(message.getChatId())
                    .text("У вашей роли нет доступа к этой команде.")
                    .build();
        } else {
            try {
                response = handler != null
                        ? handler.handle(message)
                        : SendMessage.builder()
                        .chatId(message.getChatId())
                        .text("Неизвестная команда. Напишите /help")
                        .build();
            } catch (Exception | LinkageError e) {
                e.printStackTrace();

                response = SendMessage.builder()
                        .chatId(message.getChatId())
                        .text("Произошла ошибка при выполнении команды.")
                        .build();
            }
        }

        execute(response);
    }

    private void execute(SendMessage response) {
        try {
            telegramClient.execute(response);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}
