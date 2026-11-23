package Bot.Commands.Projects;

import Bot.Commands.ICommandHandler;
import Domain.Project;
import Services.ProjectService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Map;

public class DeleteProject implements ICommandHandler {
    private final ProjectService projectService;
    private final Map<Long, Long> pendingDeletion = new HashMap<>();

    public DeleteProject(ProjectService projectService) { this.projectService = projectService; }

    @Override public String command() { return "/delete_project"; }
    @Override public String description() { return "удалить проект по ID"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();

        if (answer.equals(command())) {
            pendingDeletion.put(chatId, 0L);
            return ProjectMessage.reply(message, "Введите ID проекта для удаления. Список: /projects");
        }

        Long projectId = pendingDeletion.get(chatId);
        if (projectId == null) {
            return ProjectMessage.reply(message, "Напишите /delete_project, чтобы удалить проект.");
        }
        if (projectId == 0L) {
            try {
                Project project = projectService.getById(Long.parseLong(answer));
                pendingDeletion.put(chatId, project.getId());
                return ProjectMessage.reply(message, "Проект для удаления:\n" + ProjectMessage.format(project)
                        + "\nПодтвердите удаление: /yes или /no.");
            } catch (NumberFormatException e) {
                return ProjectMessage.reply(message, "ID должен быть числом. Введите ID проекта:");
            } catch (IllegalArgumentException e) {
                return ProjectMessage.reply(message, e.getMessage() + ". Введите другой ID:");
            }
        }

        if (answer.equalsIgnoreCase("/yes")) {
            try {
                projectService.delete(projectId);
                pendingDeletion.remove(chatId);
                return ProjectMessage.reply(message, "Проект удалён.");
            } catch (IllegalArgumentException e) {
                pendingDeletion.remove(chatId);
                return ProjectMessage.reply(message, "Не удалось удалить проект: " + e.getMessage());
            }
        }
        if (answer.equalsIgnoreCase("/no")) {
            pendingDeletion.remove(chatId);
            return ProjectMessage.reply(message, "Удаление отменено.");
        }
        return ProjectMessage.reply(message, "Ответьте /yes для удаления или /no для отмены.");
    }

    @Override public boolean isActiveForChat(Long chatId) { return pendingDeletion.containsKey(chatId); }

    @Override public void cancelForChat(Long chatId) { pendingDeletion.remove(chatId); }
}
