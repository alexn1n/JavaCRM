package Bot.Commands.Admin;

import Bot.Commands.ICommandHandler;
import Bot.Security.BotAuthorization;
import Bot.Security.WhitelistedUser;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;

public class ListUsers implements ICommandHandler {
    private final BotAuthorization authorization;

    public ListUsers(BotAuthorization authorization) {
        this.authorization = authorization;
    }

    @Override public String command() { return "/users"; }
    @Override public String description() { return "показать белый список пользователей (admin)"; }

    @Override
    public SendMessage handle(Message message) {
        List<WhitelistedUser> users = authorization.getWhitelistedUsers();
        String text;
        if (users.isEmpty()) {
            text = "Белый список пуст.";
        } else {
            StringBuilder result = new StringBuilder("Пользователи в белом списке:\n");
            for (WhitelistedUser user : users) {
                result.append(user.identity()).append(" — ").append(user.role()).append('\n');
            }
            text = result.toString();
        }
        return SendMessage.builder().chatId(message.getChatId()).text(text).build();
    }
}
