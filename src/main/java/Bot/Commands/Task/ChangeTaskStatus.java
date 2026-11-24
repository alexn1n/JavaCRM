package Bot.Commands.Task;

import Bot.Commands.ICommandHandler;
import Domain.Task;
import Domain.TaskStatus;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ChangeTaskStatus implements ICommandHandler {
    private final TaskService taskService;
    private final Map<Long, Long> waitingForStatus = new HashMap<>();

    public ChangeTaskStatus(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/change_task_status"; }
    @Override public String description() { return "изменить статус задачи"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();
        if (answer.equals(command())) {
            waitingForStatus.put(chatId, 0L);
            return TaskMessage.reply(message, "Введите ID задачи:");
        }

        Long taskId = waitingForStatus.get(chatId);
        if (taskId == null) return TaskMessage.reply(message, "Напишите /change_task_status, чтобы изменить статус.");
        if (taskId == 0L) {
            try {
                Task task = taskService.getById(Long.parseLong(answer));
                waitingForStatus.put(chatId, task.getId());
                return TaskMessage.reply(message, "Текущий статус задачи «" + task.getTitle() + "»: " + task.getStatus()
                        + "\nУкажите новый статус: /TODO, /IN_PROGRESS или /DONE:");
            } catch (NumberFormatException e) {
                return TaskMessage.reply(message, "ID задачи должен быть числом. Введите ID задачи:");
            } catch (IllegalArgumentException e) {
                return TaskMessage.reply(message, e.getMessage() + ". Введите другой ID:");
            }
        }

        String statusText = answer.startsWith("/") ? answer.substring(1) : answer;
        TaskStatus status;
        try {
            status = TaskStatus.valueOf(statusText.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return TaskMessage.reply(message, "Неизвестный статус. Используйте /TODO, /IN_PROGRESS или /DONE:");
        }
        try {
            taskService.changeStatus(taskId, status);
            Task updated = taskService.getById(taskId);
            waitingForStatus.remove(chatId);
            return TaskMessage.reply(message, "Статус задачи обновлён:\n" + TaskMessage.format(updated));
        } catch (IllegalArgumentException e) {
            waitingForStatus.remove(chatId);
            return TaskMessage.reply(message, "Не удалось изменить статус: " + e.getMessage());
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return waitingForStatus.containsKey(chatId); }
    @Override public void cancelForChat(Long chatId) { waitingForStatus.remove(chatId); }
}
