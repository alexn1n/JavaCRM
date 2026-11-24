package Bot.Commands.Task;

import Bot.Commands.ICommandHandler;
import Domain.Task;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.HashMap;
import java.util.Map;

public class DeleteTask implements ICommandHandler {
    private final TaskService taskService;
    private final Map<Long, Long> pendingDeletion = new HashMap<>();

    public DeleteTask(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/delete_task"; }
    @Override public String description() { return "удалить задачу"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();
        if (answer.equals(command())) {
            pendingDeletion.put(chatId, 0L);
            return TaskMessage.reply(message, "Введите ID задачи для удаления:");
        }

        Long taskId = pendingDeletion.get(chatId);
        if (taskId == null) return TaskMessage.reply(message, "Напишите /delete_task, чтобы удалить задачу.");
        if (taskId == 0L) {
            try {
                Task task = taskService.getById(Long.parseLong(answer));
                pendingDeletion.put(chatId, task.getId());
                return TaskMessage.reply(message, "Задача для удаления:\n" + TaskMessage.format(task)
                        + "\nПодтвердите: /yes или /no.");
            } catch (NumberFormatException e) {
                return TaskMessage.reply(message, "ID задачи должен быть числом. Введите ID задачи:");
            } catch (IllegalArgumentException e) {
                return TaskMessage.reply(message, e.getMessage() + ". Введите другой ID:");
            }
        }

        if (answer.equalsIgnoreCase("/yes")) {
            try {
                taskService.delete(taskId);
                pendingDeletion.remove(chatId);
                return TaskMessage.reply(message, "Задача удалена.");
            } catch (IllegalArgumentException e) {
                pendingDeletion.remove(chatId);
                return TaskMessage.reply(message, "Не удалось удалить задачу: " + e.getMessage());
            }
        }
        if (answer.equalsIgnoreCase("/no")) {
            pendingDeletion.remove(chatId);
            return TaskMessage.reply(message, "Удаление отменено.");
        }
        return TaskMessage.reply(message, "Ответьте /yes для удаления или /no для отмены.");
    }

    @Override public boolean isActiveForChat(Long chatId) { return pendingDeletion.containsKey(chatId); }
    @Override public void cancelForChat(Long chatId) { pendingDeletion.remove(chatId); }
}
