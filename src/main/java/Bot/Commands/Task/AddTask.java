package Bot.Commands.Task;

import Bot.Commands.ICommandHandler;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

public class AddTask implements ICommandHandler {
    private final TaskService taskService;
    private final Map<Long, Draft> drafts = new HashMap<>();

    public AddTask(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/add_task"; }
    @Override public String description() { return "добавить задачу в проект"; }

    @Override
    public SendMessage handle(Message message) {
        Long chatId = message.getChatId();
        String answer = message.getText().trim();
        if (answer.equals(command())) {
            drafts.put(chatId, new Draft());
            return TaskMessage.reply(message, "Введите ID проекта (/projects):");
        }
        Draft draft = drafts.get(chatId);
        if (draft == null) return TaskMessage.reply(message, "Напишите /add_task, чтобы добавить задачу.");

        switch (draft.step) {
            case 0 -> {
                try {
                    long projectId = Long.parseLong(answer);
                    taskService.getByProjectId(projectId); // also verifies that the project exists
                    draft.projectId = projectId;
                    draft.step = 1;
                    return TaskMessage.reply(message, "Введите название задачи:");
                } catch (NumberFormatException e) {
                    return TaskMessage.reply(message, "Неверный ID проекта: ID должен быть числом. Проверьте список командой /projects и введите ID проекта:");
                } catch (IllegalArgumentException e) {
                    return TaskMessage.reply(message, "Проект с таким ID не найден. Проверьте список командой /projects и введите другой ID:");
                }
            }
            case 1 -> {
                if (answer.isBlank()) return TaskMessage.reply(message, "Название не может быть пустым. Введите название задачи:");
                draft.title = answer;
                draft.step = 2;
                return TaskMessage.reply(message, "Введите имя исполнителя или /skip:");
            }
            case 2 -> {
                draft.assignee = answer.equalsIgnoreCase("/skip") ? null : answer;
                draft.step = 3;
                return TaskMessage.reply(message, "Введите срок в формате ГГГГ-ММ-ДД или /skip:");
            }
            case 3 -> {
                LocalDate dueDate = null;
                if (!answer.equalsIgnoreCase("/skip")) {
                    try {
                        dueDate = LocalDate.parse(answer);
                    } catch (DateTimeParseException e) {
                        return TaskMessage.reply(message, "Неверный формат даты. Используйте ГГГГ-ММ-ДД или /skip:");
                    }
                }
                try {
                    var task = taskService.add(draft.projectId, draft.title, draft.assignee, dueDate);
                    drafts.remove(chatId);
                    return TaskMessage.reply(message, "Задача создана:\n\n" + TaskMessage.format(task));
                } catch (IllegalArgumentException e) {
                    drafts.remove(chatId);
                    return TaskMessage.reply(message, "Не удалось создать задачу: " + e.getMessage());
                }
            }
            default -> {
                drafts.remove(chatId);
                return TaskMessage.reply(message, "Диалог сброшен. Начните заново: /add_task");
            }
        }
    }

    @Override public boolean isActiveForChat(Long chatId) { return drafts.containsKey(chatId); }
    @Override public void cancelForChat(Long chatId) { drafts.remove(chatId); }

    private static class Draft {
        private int step;
        private long projectId;
        private String title;
        private String assignee;
    }
}
