package Bot.Commands.Task;

import Domain.Task;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;

final class TaskMessage {
    private TaskMessage() {}

    static SendMessage reply(Message message, String text) {
        return SendMessage.builder().chatId(message.getChatId()).text(text).build();
    }

    static String format(Task task) {
        return "ID задачи: " + task.getId()
                + "\nID проекта: " + task.getProjectId()
                + "\nНазвание: " + task.getTitle()
                + "\nСтатус: " + task.getStatus()
                + "\nИсполнитель: " + (task.getAssignee() == null ? "не назначен" : task.getAssignee())
                + "\nСрок: " + (task.getDueDate() == null ? "не указан" : task.getDueDate());
    }

    static String formatList(List<Task> tasks) {
        StringBuilder result = new StringBuilder();
        for (Task task : tasks) result.append(format(task)).append("\n\n");
        return result.toString();
    }
}
