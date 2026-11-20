package Bot.Commands.Client;

import Bot.Commands.ICommandHandler;
import Domain.Client;
import Services.ClientService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;

public class ListClients implements ICommandHandler {
    private final ClientService clientService;

    public ListClients(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    public String command() {
        return "/clients";
    }

    @Override
    public String description() {
        return "список клиентов";
    }

    @Override
    public SendMessage handle(Message message) {
        return SendMessage.builder()
                .chatId(message.getChatId())
                .text(format(clientService.getAll()))
                .build();
    }

    private String format(List<Client> clients) {
        if (clients.isEmpty()) {
            return "Клиентов пока нет";
        }

        StringBuilder sb = new StringBuilder("Клиенты:\n");
        for (Client client : clients) {
            sb.append("\n")
                    .append("ID: ").append(client.getId())
                    .append("\n  ФИО:  ").append(client.getFullName())
                    .append("\n  Телефон:  ").append(client.getPhone())
                    .append("\n  Email:  ").append(client.getEmail())
                    .append("\n  Адрес:  ").append(client.getAddress()).append("\n");
        }
        return sb.toString();
    }
}
