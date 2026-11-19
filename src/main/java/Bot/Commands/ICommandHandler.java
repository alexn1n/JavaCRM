package Bot.Commands;

import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

public interface ICommandHandler {
    String command();

    String description();

    SendMessage handle(Message message);

    default boolean isActiveForChat(Long chatId) {
        return false;
    }

    default void cancelForChat(Long chatId) {
    }
}
