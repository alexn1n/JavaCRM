package Bot.Commands;

import Bot.Security.BotAuthorization;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;

public class StartCommand implements ICommandHandler {
    private final List<ICommandHandler> otherCommands;
    private final BotAuthorization authorization;

    public StartCommand(List<ICommandHandler> otherCommands, BotAuthorization authorization) {
        this.otherCommands = otherCommands;
        this.authorization = authorization;
    }

    @Override
    public String command() {
        return "/start";
    }

    @Override
    public String description() {
        return "список команд";
    }

    @Override
    public SendMessage handle(Message message) {
        Long userId = message.getFrom() == null ? null : message.getFrom().getId();
        String username = message.getFrom() == null ? null : message.getFrom().getUserName();
        List<ICommandHandler> visibleCommands = otherCommands.stream()
                .filter(command -> authorization.canUse(userId, username, command.command()))
                .toList();
        return SendMessage.builder()
                .chatId(message.getChatId())
                .text(CommandListFormatter.format(visibleCommands, true))
                .build();
    }
}
