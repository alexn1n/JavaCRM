package Bot.Commands.Client;

import Bot.Commands.ICommandHandler;
import Domain.Client;
import Services.ClientService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashSet;
import java.util.Set;

public class GetClient implements ICommandHandler {
    private final ClientService clientService;
    private final Set<Long> waitingForId = new HashSet<>();

    public GetClient(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    public String command() {
        return "/get_client";
    }

    @Override
    public String description() {
        return "найти клиента по ID";
    }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String text = message.getText().trim();

        if (text.equals(command())) {
            waitingForId.add(chatId);
            return reply(chatId, "Введите ID клиента. Его можно посмотреть командой /clients:");
        }

        if (!waitingForId.remove(chatId)) {
            return reply(chatId, "Чтобы найти клиента, напишите /get_client");
        }

        try {
            long id = Long.parseLong(text);
            Client client = clientService.getById(id);
            return reply(chatId,
                    "ID: " + client.getId()
                    + "\n  ФИО:  " + client.getFullName()
                    + "\n  Телефон:  " + client.getPhone()
                    + "\n  Email:  " + client.getEmail()
                    + "\n  Адрес:  " + client.getAddress());
        } catch (NumberFormatException e) {
            waitingForId.add(chatId);
            return reply(chatId, "ID должен быть числом. Введите ID клиента:");
        } catch (IllegalArgumentException e) {
            waitingForId.add(chatId);
            return reply(chatId, e.getMessage() + ". Введите другой ID:");
        }
    }

    @Override
    public boolean isActiveForChat(Long chatId) {
        return waitingForId.contains(chatId);
    }

    @Override
    public void cancelForChat(Long chatId) {
        waitingForId.remove(chatId);
    }

    private SendMessage reply(Long chatId, String text) {
        return SendMessage.builder().chatId(chatId).text(text).build();
    }
}
