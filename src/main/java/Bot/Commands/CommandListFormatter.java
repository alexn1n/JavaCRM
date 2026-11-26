package Bot.Commands;

import java.util.ArrayList;
import java.util.List;

final class CommandListFormatter {
    private CommandListFormatter() {}

    static String format(List<ICommandHandler> commands, boolean greeting) {
        List<ICommandHandler> clients = new ArrayList<>();
        List<ICommandHandler> projects = new ArrayList<>();
        List<ICommandHandler> tasks = new ArrayList<>();
        List<ICommandHandler> tracking = new ArrayList<>();
        List<ICommandHandler> admin = new ArrayList<>();
        List<ICommandHandler> general = new ArrayList<>();

        for (ICommandHandler command : commands) {
            if (command.command().equals("/help") || command.command().equals("/start")) continue;
            String packageName = command.getClass().getPackageName();
            if (packageName.endsWith(".Client")) {
                clients.add(command);
            } else if (packageName.endsWith(".Projects")) {
                projects.add(command);
            } else if (packageName.endsWith(".Task")) {
                tasks.add(command);
            } else if (packageName.endsWith(".Tracking")) {
                tracking.add(command);
            } else if (packageName.endsWith(".Admin")) {
                admin.add(command);
            } else {
                general.add(command);
            }
        }

        StringBuilder result = new StringBuilder(greeting ? "Привет! Команды бота:\n" : "Команды бота:\n");
        appendSection(result, "👥 Клиенты", clients);
        appendSection(result, "📁 Проекты", projects);
        appendSection(result, "✅ Задачи", tasks);
        appendSection(result, "📊 Отслеживание", tracking);
        appendSection(result, "🛡 Панель админа", admin);
        result.append('\n').append("── ⚙️ Общие команды ──\n");
        for (ICommandHandler command : general) {
            result.append(command.command()).append(" — ").append(command.description()).append('\n');
        }
        result.append("/help — показать список команд\n")
                .append("/start — начать работу с ботом\n");
        return result.toString();
    }

    private static void appendSection(StringBuilder result, String title, List<ICommandHandler> commands) {
        if (commands.isEmpty()) return;
        result.append('\n').append("── ").append(title).append(" ──\n");
        for (ICommandHandler command : commands) {
            result.append(command.command()).append(" — ").append(command.description()).append('\n');
        }
    }
}
