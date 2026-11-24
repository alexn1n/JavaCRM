package Bot.Commands.Task;

import Bot.Commands.ICommandHandler;
import Domain.Task;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ListTasks implements ICommandHandler {
    private final TaskService taskService;
    private final Set<Long> waitingForProjectId = new HashSet<>();

    public ListTasks(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/tasks"; }
    @Override public String description() { return "список задач проекта"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String text = message.getText().trim();
        String[] parts = text.split("\\s+", 2);
        if (parts.length == 1 && !waitingForProjectId.contains(chatId)) {
            waitingForProjectId.add(chatId);
            return TaskMessage.reply(message, "Введите ID проекта, задачи которого показать:");
        }
        waitingForProjectId.remove(chatId);
        try {
            long projectId = Long.parseLong(parts.length == 1 ? parts[0] : parts[1]);
            List<Task> tasks = taskService.getByProjectId(projectId);
            if (tasks.isEmpty()) return TaskMessage.reply(message, "В проекте пока нет задач.");
            StringBuilder result = new StringBuilder("Задачи проекта " + projectId + ":\n\n");
            for (Task task : tasks) result.append(TaskMessage.format(task)).append("\n\n");
            return TaskMessage.reply(message, result.toString());
        } catch (NumberFormatException e) {
            waitingForProjectId.add(chatId);
            return TaskMessage.reply(message, "ID проекта должен быть числом. Введите ID проекта:");
        } catch (IllegalArgumentException e) {
            return TaskMessage.reply(message, e.getMessage());
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return waitingForProjectId.contains(chatId); }
    @Override public void cancelForChat(Long chatId) { waitingForProjectId.remove(chatId); }
}
