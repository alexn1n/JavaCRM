package Bot.Commands.Projects;

import Bot.Commands.ICommandHandler;
import Domain.Project;
import Domain.ProjectStatus;
import Services.ProjectService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Map;

public class UpdateProject implements ICommandHandler {
    private final ProjectService projectService;
    private final Map<Long, Draft> drafts = new HashMap<>();

    public UpdateProject(ProjectService projectService) { this.projectService = projectService; }

    @Override public String command() { return "/update_project"; }
    @Override public String description() { return "изменить проект"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();
        if (answer.equals(command())) {
            drafts.put(chatId, new Draft());
            return ProjectMessage.reply(message, "Введите ID проекта. Список: /projects");
        }

        Draft draft = drafts.get(chatId);
        if (draft == null) return ProjectMessage.reply(message, "Напишите /update_project, чтобы изменить проект.");

        switch (draft.step) {
            case 0 -> {
                try {
                    Project project = projectService.getById(Long.parseLong(answer));
                    draft.id = project.getId();
                    draft.name = project.getName();
                    draft.description = project.getDescription();
                    draft.status = project.getStatus();
                    draft.step = 1;
                    return ProjectMessage.reply(message, "Текущий проект: " + project.getName()
                            + "\nВведите новое название или /skip:");
                } catch (NumberFormatException e) {
                    return ProjectMessage.reply(message, "ID должен быть числом. Введите ID проекта:");
                } catch (IllegalArgumentException e) {
                    return ProjectMessage.reply(message, e.getMessage() + ". Введите другой ID:");
                }
            }
            case 1 -> {
                if (!answer.equalsIgnoreCase("/skip")) draft.name = answer;
                draft.step = 2;
                return ProjectMessage.reply(message, "Текущее описание: " + draft.description
                        + "\nВведите новое описание или /skip:");
            }
            case 2 -> {
                if (!answer.equalsIgnoreCase("/skip")) draft.description = answer;
                draft.step = 3;
                return ProjectMessage.reply(message, "Текущий статус: " + draft.status
                        + "\nВведите статус (PLANNED, IN_PROGRESS, DONE, CANCELLED) или /skip:");
            }
            case 3 -> {
                if (!answer.equalsIgnoreCase("/skip")) {
                    try {
                        draft.status = ProjectStatus.valueOf(answer.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        return ProjectMessage.reply(message, "Неизвестный статус. Используйте PLANNED, IN_PROGRESS, DONE или CANCELLED:");
                    }
                }
                try {
                    projectService.update(draft.id, draft.name, draft.description, draft.status);
                    Project updated = projectService.getById(draft.id);
                    drafts.remove(chatId);
                    return ProjectMessage.reply(message, "Проект обновлён:\n" + ProjectMessage.format(updated));
                } catch (IllegalArgumentException e) {
                    drafts.remove(chatId);
                    return ProjectMessage.reply(message, "Не удалось обновить проект: " + e.getMessage());
                }
            }
            default -> {
                drafts.remove(chatId);
                return ProjectMessage.reply(message, "Диалог сброшен. Начните заново: /update_project");
            }
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return drafts.containsKey(chatId); }

    @Override public void cancelForChat(Long chatId) { drafts.remove(chatId); }

    private static class Draft {
        private int step;
        private long id;
        private String name;
        private String description;
        private ProjectStatus status;
    }
}
