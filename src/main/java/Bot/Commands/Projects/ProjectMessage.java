package Bot.Commands.Projects;

import Domain.Project;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;

final class ProjectMessage {
    private ProjectMessage() {}

    static SendMessage reply(Message message, String text) {
        return SendMessage.builder().chatId(message.getChatId()).text(text).build();
    }

    static String format(Project project) {
        return "ID: " + project.getId()
                + "\nНазвание: " + project.getName()
                + "\nОписание: " + (project.getDescription() == null ? "" : project.getDescription())
                + "\nСтатус: " + project.getStatus()
                + "\nID клиентов: " + project.getClientIds();
    }

    static String formatList(Iterable<Project> projects) {
        StringBuilder result = new StringBuilder("Проекты:\n\n");
        for (Project project : projects) {
            result.append(format(project)).append("\n\n");
        }
        return result.toString();
    }
}
