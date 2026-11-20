package Bot.Commands.Client;

import Bot.Commands.ICommandHandler;
import Domain.Client;
import Services.ClientService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;
import java.util.Locale;

abstract class AbstractSearchClientCommand implements ICommandHandler {
    private final ClientService clientService;

    AbstractSearchClientCommand(ClientService clientService) {
        this.clientService = clientService;
    }

    protected abstract String fieldName();

    protected abstract String commandArgument();

    protected abstract String value(Client client);

    @Override
    public SendMessage handle(Message message) {
        String text = message.getText().trim();
        String[] commandParts = text.split("\\s+", 2);
        if (commandParts.length < 2 || commandParts[1].isBlank()) {
            return reply(message, "Укажите " + fieldName() + " после команды." +
                    "\nПример: " + command() + " " + commandArgument());
        }

        String query = commandParts[1].trim().toLowerCase(Locale.ROOT);
        List<Client> matches = clientService.getAll().stream()
                .filter(client -> value(client) != null
                        && value(client).toLowerCase(Locale.ROOT).contains(query))
                .toList();

        if (matches.isEmpty()) {
            return reply(message, "Клиенты по запросу не найдены.");
        }

        StringBuilder result = new StringBuilder("Найденные клиенты:\n");
        for (Client client : matches) {
            result.append("\nID: ").append(client.getId())
                    .append("\nФИО: ").append(client.getFullName())
                    .append("\nТелефон: ").append(client.getPhone())
                    .append("\nEmail: ").append(client.getEmail())
                    .append("\nАдрес: ").append(client.getAddress()).append('\n');
        }
        return reply(message, result.toString());
    }

    private SendMessage reply(Message message, String text) {
        return SendMessage.builder().chatId(message.getChatId()).text(text).build();
    }
}
