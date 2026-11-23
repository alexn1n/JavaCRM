package Bot.Commands.Projects;

import Bot.Commands.ICommandHandler;
import Services.ProjectService;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

public class ListProjects implements ICommandHandler {
    private final ProjectService projectService;

    public ListProjects(ProjectService projectService) { this.projectService = projectService; }

    @Override public String command() { return "/projects"; }
    @Override public String description() { return "список проектов"; }

    @Override
    public SendMessage handle(Message message) {
        var projects = projectService.getAll();
        if (projects.isEmpty()) {
            return SendMessage.builder().chatId(message.getChatId()).text("Проектов пока нет.").build();
        }
        return SendMessage.builder()
                .chatId(message.getChatId())
                .text(ProjectMessage.formatList(projects))
                .build();
    }
}
