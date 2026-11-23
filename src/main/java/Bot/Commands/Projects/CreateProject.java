package Bot.Commands.Projects;

import Bot.Commands.ICommandHandler;
import Domain.Client;
import Domain.ProjectStatus;
import Services.ClientService;
import Services.ProjectService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CreateProject implements ICommandHandler {
    private final ProjectService projectService;
    private final ClientService clientService;
    private final Map<Long, Draft> drafts = new HashMap<>();

    public CreateProject(ProjectService projectService, ClientService clientService) {
        this.projectService = projectService;
        this.clientService = clientService;
    }

    @Override public String command() { return "/create_project"; }
    @Override public String description() { return "создать проект"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();
        if (answer.equals(command())) {
            drafts.put(chatId, new Draft());
            return ProjectMessage.reply(message, "Введите название проекта:");
        }

        Draft draft = drafts.get(chatId);
        if (draft == null) return ProjectMessage.reply(message, "Напишите /create_project, чтобы создать проект.");

        switch (draft.step) {
            case 0 -> {
                if (answer.isBlank()) return ProjectMessage.reply(message, "Название не может быть пустым. Введите название:");
                draft.name = answer;
                draft.step = 1;
                return ProjectMessage.reply(message, "Введите описание проекта или /skip:");
            }
            case 1 -> {
                draft.description = answer.equalsIgnoreCase("/skip") ? "" : answer;
                draft.step = 2;
                return ProjectMessage.reply(message, "Укажите статус проекта:\n /PLANNED, /IN_PROGRESS, /DONE или /CANCELLED:");
            }
            case 2 -> {
                try {
                    String status = answer.startsWith("/") ? answer.substring(1) : answer;
                    draft.status = ProjectStatus.valueOf(status.toUpperCase());
                    draft.step = 3;
                    return ProjectMessage.reply(message, "Введите ID клиентов через запятую или /skip, если клиентов пока нет.\n"
                            + formatClients(clientService.getAll()));
                } catch (IllegalArgumentException e) {
                    return ProjectMessage.reply(message, "Неизвестный статус.\nИспользуйте /PLANNED, /IN_PROGRESS, /DONE или /CANCELLED:");
                }
            }
            case 3 -> {
                List<Long> clientIds;
                try {
                    clientIds = parseClientIds(answer);
                } catch (NumberFormatException e) {
                    return ProjectMessage.reply(message, "ID клиентов должны быть числами. Введите ID через запятую или /skip:");
                } catch (IllegalArgumentException e) {
                    return ProjectMessage.reply(message, e.getMessage() + "\nПопробуйте ещё раз или введите /skip:");
                }

                try {
                    var project = projectService.add(draft.name, draft.description, draft.status, clientIds);
                    drafts.remove(chatId);
                    return ProjectMessage.reply(message, "Проект создан:\n\n" + ProjectMessage.format(project));
                } catch (IllegalArgumentException e) {
                    drafts.remove(chatId);
                    return ProjectMessage.reply(message, "Не удалось создать проект: " + e.getMessage());
                }
            }
            default -> {
                drafts.remove(chatId);
                return ProjectMessage.reply(message, "Диалог сброшен. Начните заново: /create_project");
            }
        }
    }

    private List<Long> parseClientIds(String answer) {
        List<Long> ids = new ArrayList<>();
        if (answer.isBlank() || answer.equalsIgnoreCase("/skip")) return ids;

        for (String value : answer.split(",")) {
            long id = Long.parseLong(value.trim());
            clientService.getById(id);
            if (!ids.contains(id)) ids.add(id);
        }
        return ids;
    }

    private String formatClients(List<Client> clients) {
        if (clients.isEmpty()) return "Клиентов пока нет.";
        StringBuilder result = new StringBuilder("Клиенты:\n");
        for (Client client : clients) {
            result.append(client.getId()).append(" — ").append(client.getFullName()).append('\n');
        }
        return result.toString();
    }

    @Override public boolean isActiveForChat(Long chatId) { return drafts.containsKey(chatId); }

    @Override public void cancelForChat(Long chatId) { drafts.remove(chatId); }

    private static class Draft {
        private int step;
        private String name;
        private String description;
        private ProjectStatus status;
    }
}
