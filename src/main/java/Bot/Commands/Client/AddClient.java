package Bot.Commands.Client;

import Bot.Commands.ICommandHandler;
import Services.ClientService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Map;

public class AddClient implements ICommandHandler {
    private final ClientService clientService;
    private final Map<Long, Draft> drafts = new HashMap<>();

    public AddClient(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    public String command() { return "/add_client"; }

    @Override
    public String description() { return "добавить клиента"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();

        if (answer.equals(command())) {
            drafts.put(chatId, new Draft());
            return reply(chatId, "Введите ФИО клиента:");
        }

        Draft draft = drafts.get(chatId);
        if (draft == null) {
            return reply(chatId, "Чтобы добавить клиента, напишите /add_client");
        }

        switch (draft.step) {
            case 0 -> {
                draft.fullName = answer;
                draft.step = 1;
                return reply(chatId, "Введите номер телефона:");
            }
            case 1 -> {
                draft.phone = answer;
                draft.step = 2;
                return reply(chatId, "Введите email:");
            }
            case 2 -> {
                draft.email = answer;
                draft.step = 3;
                return reply(chatId, "Введите адрес:");
            }
            case 3 -> {
                drafts.remove(chatId);
                try {
                    clientService.add(draft.fullName, draft.phone, draft.email, answer);
                    return reply(chatId, "Клиент добавлен.");
                } catch (IllegalArgumentException e) {
                    return reply(chatId, "Не удалось добавить клиента: " + e.getMessage());
                }
            }
            default -> {
                drafts.remove(chatId);
                return reply(chatId, "Диалог сброшен. Начните заново: /add_client");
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
        private String fullName;
        private String phone;
        private String email;
    }
}
