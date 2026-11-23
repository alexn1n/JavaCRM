package Bot.Commands.Projects;

import Bot.Commands.ICommandHandler;
import Services.ProjectService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

public class GetProject implements ICommandHandler {
    private final ProjectService projectService;

    public GetProject(ProjectService projectService) { this.projectService = projectService; }

    @Override public String command() { return "/get_project"; }
    @Override public String description() { return "показать проект по ID"; }

    @Override
    public SendMessage handle(Message message) {
        String[] parts = message.getText().trim().split("\\s+", 2);
        if (parts.length < 2) {
            return ProjectMessage.reply(message, "Укажите ID проекта. Пример: /get_project 1");
        }
        try {
            return ProjectMessage.reply(message,
                    ProjectMessage.format(projectService.getById(Long.parseLong(parts[1]))));
        } catch (NumberFormatException e) {
            return ProjectMessage.reply(message, "ID проекта должен быть числом.");
        } catch (IllegalArgumentException e) {
            return ProjectMessage.reply(message, e.getMessage());
        }
    }
}
