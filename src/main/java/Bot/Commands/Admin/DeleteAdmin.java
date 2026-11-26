package Bot.Commands.Admin;

import Bot.Commands.ICommandHandler;
import Bot.Security.BotAuthorization;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class DeleteAdmin implements ICommandHandler {
    private final BotAuthorization authorization;
    private final Map<Long, String> pending = new HashMap<>();
    private final Set<Long> waitingForIdentity = new HashSet<>();

    public DeleteAdmin(BotAuthorization authorization) { this.authorization = authorization; }

    @Override public String command() { return "/delete_admin"; }
    @Override public String description() { return "снять права администратора (admin)"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String text = message.getText().trim();
        String[] parts = text.split("\\s+", 2);
        String enteredCommand = parts[0].split("@")[0];
        if (enteredCommand.equals(command()) && parts.length == 1) {
            pending.remove(chatId);
            waitingForIdentity.add(chatId);
            return reply(message, "Введите Telegram ID или username администратора, которого нужно понизить:");
        }

        String identity = pending.get(chatId);
        if (enteredCommand.equals(command()) && parts.length == 2) {
            identity = parts[1].trim();
            pending.put(chatId, identity);
            waitingForIdentity.remove(chatId);
            return askConfirmation(message, identity);
        }
        if (identity == null && waitingForIdentity.remove(chatId)) {
            pending.put(chatId, text);
            return askConfirmation(message, text);
        }
        if (identity == null) {
            return reply(message, "Напишите /delete_admin, чтобы снять права администратора.");
        }
        if (text.equalsIgnoreCase("/no")) {
            pending.remove(chatId);
            return reply(message, "Снятие прав администратора отменено.");
        }
        if (!text.equalsIgnoreCase("/yes")) {
            return reply(message, "Ответьте /yes для подтверждения или /no для отмены.");
        }

        try {
            boolean removed = authorization.removeAdmin(identity);
            pending.remove(chatId);
            return reply(message, removed
                    ? "Права администратора сняты с " + identity + "."
                    : "Администратор " + identity + " не найден.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            pending.remove(chatId);
            return reply(message, "Не удалось снять права: " + e.getMessage());
        }
    }

    @Override public boolean isActiveForChat(Long chatId) {
        return pending.containsKey(chatId) || waitingForIdentity.contains(chatId);
    }

    @Override public void cancelForChat(Long chatId) {
        pending.remove(chatId);
        waitingForIdentity.remove(chatId);
    }

    private SendMessage reply(Message message, String text) {
        return SendMessage.builder().chatId(message.getChatId()).text(text).build();
    }

    private SendMessage askConfirmation(Message message, String identity) {
        String display = identity.startsWith("@") || !identity.matches("\\d+")
                ? "@" + identity.replaceFirst("^@", "") : "ID " + identity;
        return reply(message, "Снять права администратора у " + display + "?\nОтветьте /yes или /no.");
    }
}
