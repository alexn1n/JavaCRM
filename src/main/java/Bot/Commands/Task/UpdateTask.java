package Bot.Commands.Task;

import Bot.Commands.ICommandHandler;
import Domain.Task;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

public class UpdateTask implements ICommandHandler {
    private final TaskService taskService;
    private final Map<Long, Draft> drafts = new HashMap<>();

    public UpdateTask(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/update_task"; }
    @Override public String description() { return "изменить задачу"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();
        if (answer.equals(command())) {
            drafts.put(chatId, new Draft());
            return TaskMessage.reply(message, "Введите ID задачи. Список: /tasks");
        }
        Draft draft = drafts.get(chatId);
        if (draft == null) return TaskMessage.reply(message, "Напишите /update_task, чтобы изменить задачу.");

        switch (draft.step) {
            case 0 -> {
                try {
                    Task task = taskService.getById(Long.parseLong(answer));
                    draft.id = task.getId();
                    draft.title = task.getTitle();
                    draft.assignee = task.getAssignee();
                    draft.dueDate = task.getDueDate();
                    draft.step = 1;
                    return TaskMessage.reply(message, "Текущая задача:\n" + TaskMessage.format(task)
                            + "\nВведите новое название или /skip:");
                } catch (NumberFormatException e) {
                    return TaskMessage.reply(message, "ID задачи должен быть числом. Введите ID задачи:");
                } catch (IllegalArgumentException e) {
                    return TaskMessage.reply(message, e.getMessage() + ". Введите другой ID:");
                }
            }
            case 1 -> {
                if (!answer.equalsIgnoreCase("/skip")) draft.title = answer;
                draft.step = 2;
                return TaskMessage.reply(message, "Текущий исполнитель: "
                        + (draft.assignee == null ? "не назначен" : draft.assignee)
                        + "\nВведите нового исполнителя или /skip:");
            }
            case 2 -> {
                if (!answer.equalsIgnoreCase("/skip")) draft.assignee = answer;
                draft.step = 3;
                return TaskMessage.reply(message, "Текущий срок: "
                        + (draft.dueDate == null ? "не указан" : draft.dueDate)
                        + "\nВведите новый срок ГГГГ-ММ-ДД или /skip:");
            }
            case 3 -> {
                if (!answer.equalsIgnoreCase("/skip")) {
                    try {
                        draft.dueDate = LocalDate.parse(answer);
                    } catch (DateTimeParseException e) {
                        return TaskMessage.reply(message, "Неверный формат даты. Используйте ГГГГ-ММ-ДД или /skip:");
                    }
                }
                try {
                    taskService.update(draft.id, draft.title, draft.assignee, draft.dueDate);
                    Task updated = taskService.getById(draft.id);
                    drafts.remove(chatId);
                    return TaskMessage.reply(message, "Задача обновлена:\n" + TaskMessage.format(updated));
                } catch (IllegalArgumentException e) {
                    drafts.remove(chatId);
                    return TaskMessage.reply(message, "Не удалось обновить задачу: " + e.getMessage());
                }
            }
            default -> {
                drafts.remove(chatId);
                return TaskMessage.reply(message, "Диалог сброшен. Начните заново: /update_task");
            }
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return drafts.containsKey(chatId); }
    @Override public void cancelForChat(Long chatId) { drafts.remove(chatId); }

    private static class Draft {
        private int step;
        private long id;
        private String title;
        private String assignee;
        private LocalDate dueDate;
    }
}
