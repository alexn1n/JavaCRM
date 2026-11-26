package Bot.Commands;

import Bot.Security.BotAuthorization;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;

public class HelpCommand implements ICommandHandler {
    private final List<ICommandHandler> commands;
    private final BotAuthorization authorization;

    public HelpCommand(List<ICommandHandler> commands, BotAuthorization authorization) {
        this.commands = List.copyOf(commands);
        this.authorization = authorization;
    }

    @Override
    public String command() {
        return "/help";
    }

    @Override
    public String description() {
        return "показать список команд";
    }

    @Override
    public SendMessage handle(Message message) {
        Long userId = message.getFrom() == null ? null : message.getFrom().getId();
        String username = message.getFrom() == null ? null : message.getFrom().getUserName();
        List<ICommandHandler> visibleCommands = commands.stream()
                .filter(command -> authorization.canUse(userId, username, command.command()))
                .toList();
        return SendMessage.builder()
                .chatId(message.getChatId())
                .text(CommandListFormatter.format(visibleCommands, false))
                .build();
    }
}
