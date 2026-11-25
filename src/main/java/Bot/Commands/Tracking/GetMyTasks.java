package Bot.Commands.Tracking;

import Bot.Commands.ICommandHandler;
import Domain.Task;
import Services.TaskService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.List;

public class GetMyTasks implements ICommandHandler {
    private final TaskService taskService;

    public GetMyTasks(TaskService taskService) { this.taskService = taskService; }
    @Override public String command() { return "/my_tasks"; }
    @Override public String description() { return "показать мои задачи"; }

    @Override
    public SendMessage handle(Message message) {
        if (message.getFrom() == null || message.getFrom().getId() == null) {
            return TrackingMessage.reply(message, "Не удалось определить ваш Telegram ID.");
        }
        long userId = message.getFrom().getId();
        String username = message.getFrom().getUserName();
        List<Task> tasks = taskService.getMyTasks(userId, username);
        if (tasks.isEmpty()) return TrackingMessage.reply(message, "На вас задач не назначено.");
        return TrackingMessage.reply(message, "Ваш Telegram ID: " + userId + "\nВаши задачи:\n\n"
                + TrackingMessage.formatList(tasks));
    }
}
