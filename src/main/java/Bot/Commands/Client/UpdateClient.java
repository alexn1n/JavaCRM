package Bot.Commands.Client;

import Bot.Commands.ICommandHandler;
import Domain.Client;
import Services.ClientService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Map;

public class UpdateClient implements ICommandHandler {
    private final ClientService clientService;
    private final Map<Long, Draft> drafts = new HashMap<>();

    public UpdateClient(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    public String command() {
        return "/update";
    }

    @Override
    public String description() {
        return "обновление данных клиента";
    }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();

        if (answer.equals(command())) {
            drafts.put(chatId, new Draft());
            return reply(chatId, "Введите ID клиента, данные которого нужно изменить. ID можно посмотреть командой /clients:");
        }

        Draft draft = drafts.get(chatId);
        if (draft == null) {
            return reply(chatId, "Чтобы изменить данные клиента, напишите /update");
        }

        switch (draft.step) {
            case 0 -> {
                try {
                    long id = Long.parseLong(answer);
                    Client client = clientService.getById(id);
                    draft.id = id;
                    draft.fullName = client.getFullName();
                    draft.phone = client.getPhone();
                    draft.email = client.getEmail();
                    draft.address = client.getAddress();
                    draft.step = 1;
                    return reply(chatId, "Текущий клиент: " + client.getFullName()
                            + "\nВведите новое ФИО или /skip:");
                } catch (NumberFormatException e) {
                    return reply(chatId, "ID должен быть числом. Введите ID клиента:");
                } catch (IllegalArgumentException e) {
                    return reply(chatId, e.getMessage() + ". Введите другой ID:");
                }
            }
            case 1 -> {
                if (!answer.equalsIgnoreCase("/skip")) {
                    draft.fullName = answer;
                }
                draft.step = 2;
                return reply(chatId, "Текущий телефон: " + draft.phone
                        + "\nВведите новый номер телефона или /skip:");
            }
            case 2 -> {
                if (!answer.equalsIgnoreCase("/skip")) {
                    draft.phone = answer;
                }
                draft.step = 3;
                return reply(chatId, "Текущий email: " + draft.email
                        + "\nВведите новый email или /skip:");
            }
            case 3 -> {
                if (!answer.equalsIgnoreCase("/skip")) {
                    draft.email = answer;
                }
                draft.step = 4;
                return reply(chatId, "Текущий адрес: " + draft.address
                        + "\nВведите новый адрес или /skip:");
            }
            case 4 -> {
                try {
                    if (!answer.equalsIgnoreCase("/skip")) {
                        draft.address = answer;
                    }
                    clientService.update(draft.id, draft.fullName, draft.phone, draft.email, draft.address);
                    drafts.remove(chatId);
                    return reply(chatId, "Данные клиента обновлены.");
                } catch (IllegalArgumentException e) {
                    drafts.remove(chatId);
                    return reply(chatId, "Не удалось обновить клиента: " + e.getMessage()
                            + "\nНачните заново командой /update.");
                }
            }
            default -> {
                drafts.remove(chatId);
                return reply(chatId, "Диалог сброшен. Начните заново: /update");
            }
        }
    }

    @Override
    public boolean isActiveForChat(Long chatId) {
        return drafts.containsKey(chatId);
    }

    @Override
    public void cancelForChat(Long chatId) {
        drafts.remove(chatId);
    }

    private SendMessage reply(Long chatId, String text) {
        return SendMessage.builder().chatId(chatId).text(text).build();
    }

    private static class Draft {
        private int step;
        private long id;
        private String fullName;
        private String phone;
        private String email;
        private String address;
    }
}
