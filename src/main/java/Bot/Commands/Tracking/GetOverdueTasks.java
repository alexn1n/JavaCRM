package Bot.Commands.Tracking;

import Bot.Commands.ICommandHandler;
import Domain.Task;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;

public class GetOverdueTasks implements ICommandHandler {
    private final TaskService taskService;

    public GetOverdueTasks(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/overdue_tasks"; }
    @Override public String description() { return "показать просроченные задачи"; }

    @Override
    public SendMessage handle(Message message) {
        List<Task> tasks = taskService.getOverdueTasks();
        if (tasks.isEmpty()) return TrackingMessage.reply(message, "Просроченных задач нет.");
        return TrackingMessage.reply(message, "Просроченные задачи:\n\n" + TrackingMessage.formatList(tasks));
    }
}
