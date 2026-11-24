package Bot.Commands.Task;

import Bot.Commands.ICommandHandler;
import Domain.Task;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Map;

public class AssignTask implements ICommandHandler {
    private final TaskService taskService;
    private final Map<Long, Long> pendingAssignment = new HashMap<>();

    public AssignTask(TaskService taskService) { this.taskService = taskService; }

    @Override public String command() { return "/assign_task"; }
    @Override public String description() { return "назначить исполнителя задачи"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();
        if (answer.equals(command())) {
            pendingAssignment.put(chatId, 0L);
            return TaskMessage.reply(message, "Введите ID задачи. Список задач: /tasks");
        }

        Long taskId = pendingAssignment.get(chatId);
        if (taskId == null) {
            return TaskMessage.reply(message, "Напишите /assign_task, чтобы назначить исполнителя.");
        }
        if (taskId == 0L) {
            try {
                Task task = taskService.getById(Long.parseLong(answer));
                pendingAssignment.put(chatId, task.getId());
                return TaskMessage.reply(message, "Текущий исполнитель: "
                        + (task.getAssignee() == null ? "не назначен" : task.getAssignee())
                        + "\nВведите Telegram ID нового исполнителя или /skip, чтобы снять назначение:");
            } catch (NumberFormatException e) {
                return TaskMessage.reply(message, "ID задачи должен быть числом. Введите ID задачи:");
            } catch (IllegalArgumentException e) {
                return TaskMessage.reply(message, e.getMessage() + ". Введите другой ID:");
            }
        }

        String assignee = answer.equalsIgnoreCase("/skip") ? null : answer;
        try {
            taskService.assign(taskId, assignee);
            Task updated = taskService.getById(taskId);
            pendingAssignment.remove(chatId);
            return TaskMessage.reply(message, "Исполнитель обновлён:\n" + TaskMessage.format(updated));
        } catch (IllegalArgumentException e) {
            pendingAssignment.remove(chatId);
            return TaskMessage.reply(message, "Не удалось назначить исполнителя: " + e.getMessage());
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return pendingAssignment.containsKey(chatId); }
    @Override public void cancelForChat(Long chatId) { pendingAssignment.remove(chatId); }
}
