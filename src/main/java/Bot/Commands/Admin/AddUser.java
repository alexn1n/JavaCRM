package Bot.Commands.Admin;

import Bot.Commands.ICommandHandler;
import Bot.Security.BotAuthorization;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashSet;
import java.util.Set;

public class AddUser implements ICommandHandler {
    private final BotAuthorization authorization;
    private final Set<Long> waitingForIdentity = new HashSet<>();

    public AddUser(BotAuthorization authorization) {
        this.authorization = authorization;
    }

    @Override public String command() { return "/add_user"; }
    @Override public String description() { return "добавить пользователя в белый список (admin)"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String text = message.getText().trim();
        String[] parts = text.split("\\s+", 2);
        if (parts.length == 1 && !waitingForIdentity.remove(chatId)) {
            waitingForIdentity.add(chatId);
            return reply(message, "Введите Telegram ID или username пользователя:");
        }

        String identity = parts.length == 2 ? parts[1].trim() : text;
        waitingForIdentity.remove(chatId);
        try {
            boolean added = authorization.addUser(identity);
            return reply(message, added
                    ? "Пользователь добавлен в белый список с ролью USER."
                    : "Этот пользователь уже есть в белом списке.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            waitingForIdentity.add(chatId);
            return reply(message, "Не удалось добавить пользователя: " + e.getMessage()
                    + "\nВведите Telegram ID или username:");
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return waitingForIdentity.contains(chatId); }
    @Override public void cancelForChat(Long chatId) { waitingForIdentity.remove(chatId); }

    private SendMessage reply(Message message, String text) {
        return SendMessage.builder().chatId(message.getChatId()).text(text).build();
    }
}
