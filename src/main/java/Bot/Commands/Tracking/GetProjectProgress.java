package Bot.Commands.Tracking;

import Bot.Commands.ICommandHandler;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashSet;
import java.util.Set;

public class GetProjectProgress implements ICommandHandler {
    private final TaskService taskService;
    private final Set<Long> waitingForProjectId = new HashSet<>();

    public GetProjectProgress(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/project_progress"; }
    @Override public String description() { return "процент выполненных задач проекта"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String text = message.getText().trim();
        String[] parts = text.split("\\s+", 2);
        if (parts.length == 1 && !waitingForProjectId.contains(chatId)) {
            waitingForProjectId.add(chatId);
            return TrackingMessage.reply(message, "Введите ID проекта. Список: /projects");
        }
        String idText = parts.length == 1 ? parts[0] : parts[1];
        try {
            long projectId = Long.parseLong(idText);
            int progress = taskService.getProjectProgress(projectId);
            waitingForProjectId.remove(chatId);
            return TrackingMessage.reply(message, "Выполнено задач проекта: " + progress + "%");
        } catch (NumberFormatException e) {
            waitingForProjectId.add(chatId);
            return TrackingMessage.reply(message, "ID проекта должен быть числом. Проверьте /projects и введите ID:");
        } catch (IllegalArgumentException e) {
            waitingForProjectId.remove(chatId);
            return TrackingMessage.reply(message, e.getMessage());
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return waitingForProjectId.contains(chatId); }
    @Override public void cancelForChat(Long chatId) { waitingForProjectId.remove(chatId); }
}
