package Bot.Commands.Projects;

import Bot.Commands.ICommandHandler;
import Domain.Project;
import Domain.ProjectStatus;
import Services.ProjectService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class UpdateStatus implements ICommandHandler {
    private final ProjectService projectService;
    private final Map<Long, Long> waitingForStatus = new HashMap<>();

    public UpdateStatus(ProjectService projectService) { this.projectService = projectService; }

    @Override public String command() { return "/update_project_status"; }
    @Override public String description() { return "изменить статус проекта"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();

        if (answer.equals(command())) {
            waitingForStatus.put(chatId, 0L);
            return ProjectMessage.reply(message, "Введите ID проекта. Список: /projects");
        }

        Long projectId = waitingForStatus.get(chatId);
        if (projectId == null) {
            return ProjectMessage.reply(message, "Напишите /update_status, чтобы изменить статус проекта.");
        }
        if (projectId == 0L) {
            try {
                Project project = projectService.getById(Long.parseLong(answer));
                waitingForStatus.put(chatId, project.getId());
                return ProjectMessage.reply(message, "Текущий статус проекта «" + project.getName() + "»: "
                        + project.getStatus() + "\nУкажите новый статус: /PLANNED, /IN_PROGRESS, /DONE или /CANCELLED:");
            } catch (NumberFormatException e) {
                return ProjectMessage.reply(message, "ID должен быть числом. Введите ID проекта:");
            } catch (IllegalArgumentException e) {
                return ProjectMessage.reply(message, e.getMessage() + ". Введите другой ID:");
            }
        }

        String statusText = answer.startsWith("/") ? answer.substring(1) : answer;
        ProjectStatus status;
        try {
            status = ProjectStatus.valueOf(statusText.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return ProjectMessage.reply(message, "Неизвестный статус. Используйте /PLANNED, /IN_PROGRESS, /DONE или /CANCELLED:");
        }

        try {
            projectService.updateStatus(projectId, status);
            Project updated = projectService.getById(projectId);
            waitingForStatus.remove(chatId);
            return ProjectMessage.reply(message, "Статус проекта обновлён:\n" + ProjectMessage.format(updated));
        } catch (IllegalArgumentException e) {
            waitingForStatus.remove(chatId);
            return ProjectMessage.reply(message, "Не удалось обновить статус: " + e.getMessage());
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return waitingForStatus.containsKey(chatId); }

    @Override public void cancelForChat(Long chatId) { waitingForStatus.remove(chatId); }
}
