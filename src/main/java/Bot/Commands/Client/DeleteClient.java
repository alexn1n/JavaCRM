package Bot.Commands.Client;

import Bot.Commands.ICommandHandler;
import Domain.Client;
import Services.ClientService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Map;

public class DeleteClient implements ICommandHandler {
    private final ClientService clientService;
    private final Map<Long, Long> pendingDeletion = new HashMap<>();

    public DeleteClient(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    public String command() {
        return "/delete_client";
    }

    @Override
    public String description() {
        return "удалить клиента по ID";
    }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String text = message.getText().trim();

        if (text.equals(command())) {
            pendingDeletion.put(chatId, 0L);
            return reply(chatId, "Введите ID клиента для удаления. Его можно посмотреть командой /clients:");
        }

        Long pendingId = pendingDeletion.get(chatId);
        if (pendingId == null) {
            return reply(chatId, "Чтобы удалить клиента, напишите /delete_client");
        }

        if (pendingId == 0L) {
            try {
                long id = Long.parseLong(text);
                Client client = clientService.getById(id);
                pendingDeletion.put(chatId, id);
                return reply(chatId, "Информация о клиенте:\n\n"
                        + "ID: " + client.getId() + "\n"
                        + "ФИО: " + client.getFullName() + "\n"
                        + "Телефон: " + client.getPhone() + "\n"
                        + "Email: " + client.getEmail() + "\n"
                        + "Адрес: " + client.getAddress() + "\n\n"
                        + "Удалить этого клиента? Ответьте /yes или /no.");
            } catch (NumberFormatException e) {
                return reply(chatId, "ID должен быть числом. Введите ID клиента:");
            } catch (IllegalArgumentException e) {
                return reply(chatId, e.getMessage() + ". Введите другой ID:");
            }
        }

        if (text.equalsIgnoreCase("/yes")) {
            try {
                clientService.delete(pendingId);
                pendingDeletion.remove(chatId);
                return reply(chatId, "Клиент удалён.");
            } catch (IllegalArgumentException e) {
                pendingDeletion.remove(chatId);
                return reply(chatId, "Не удалось удалить клиента: " + e.getMessage());
            }
        }
        if (text.equalsIgnoreCase("/no")) {
            pendingDeletion.remove(chatId);
            return reply(chatId, "Удаление отменено.");
        }
        return reply(chatId, "\nОтветьте /yes для удаления или /no для отмены.");
    }

    @Override
    public boolean isActiveForChat(Long chatId) {
        return pendingDeletion.containsKey(chatId);
    }

    @Override
    public void cancelForChat(Long chatId) {
        pendingDeletion.remove(chatId);
    }

    private SendMessage reply(Long chatId, String text) {
        return SendMessage.builder().chatId(chatId).text(text).build();
    }
}
