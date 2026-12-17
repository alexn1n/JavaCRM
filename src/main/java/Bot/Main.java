package Bot;

import Bot.Commands.ICommandHandler;
import Bot.Security.BotAuthorization;
import Infrastructure.InMemoryClientRepository;
import Infrastructure.InMemoryProjectRepository;
import Infrastructure.InMemoryTaskRepository;
import Infrastructure.database;
import Infrastructure.JdbcClientRepository;
import Infrastructure.JdbcProjectRepository;
import Infrastructure.JdbcTaskRepository;
import Services.ClientService;
import Services.ProjectService;
import Services.TaskService;
import Domain.IClientRepository;
import Domain.IProjectRepository;
import Domain.ITaskRepository;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import Infrastructure.Idatabase;
import Infrastructure.SQLiteDatabase;

import java.util.List;

public class Main {
    public static List<ICommandHandler> createCommands(ClientService clientService, ProjectService projectService,
                                                       TaskService taskService, BotAuthorization authorization)
            throws ReflectiveOperationException {
        return CommandRegistry.createCommands(clientService, projectService, taskService, authorization);
    }

    /// Обязательно надо задать в env:
    /// BOT_SUPER_ADMIN – никнейм в тг, владелец
    ///
    /// не обязательно, но можно заранее их задать:
    /// BOT_ADMIN_IDS – через запятую ники, у кого будут права админа
    /// BOT_USER_IDS – через запятую ники, тех кто входит в белый список пользователей. Чтобы чужие не заходили и не пользовались ботом

    public static void main(String[] args) throws Exception {
        String botToken = System.getenv("BOT_TOKEN");
        if (botToken == null || botToken.isBlank()) {
            throw new IllegalStateException("Не задана переменная окружения BOT_TOKEN");
        }
        String dbType = System.getenv("DB_TYPE");

        IClientRepository clientRepository;
        IProjectRepository projectRepository;
        ITaskRepository taskRepository;

        if ("memory".equalsIgnoreCase(dbType)) {

            clientRepository = new InMemoryClientRepository();
            projectRepository = new InMemoryProjectRepository();
            taskRepository = new InMemoryTaskRepository();

        } else {

            Idatabase db;

            if ("sqlite".equalsIgnoreCase(dbType)) {
                db = new SQLiteDatabase();
                System.out.println("Используется SQLite");

            } else if (dbType == null
                    || "postgres".equalsIgnoreCase(dbType)) {

                db = new database();
                System.out.println("Используется PostgreSQL");

            } else {
                throw new IllegalArgumentException(
                        "Неизвестный тип базы данных: " + dbType
                );
            }

            db.initialize();

            clientRepository = new JdbcClientRepository(db);
            projectRepository = new JdbcProjectRepository(db);
            taskRepository = new JdbcTaskRepository(db);
        }
        ClientService clientService = new ClientService(clientRepository);
        ProjectService projectService = new ProjectService(projectRepository);
        TaskService taskService = new TaskService(taskRepository, projectService);
        BotAuthorization authorization = BotAuthorization.fromEnvironment();

        List<ICommandHandler> commands = createCommands(clientService, projectService, taskService, authorization);

        try (TelegramBotsLongPollingApplication botsApplication = new TelegramBotsLongPollingApplication()) {
            botsApplication.registerBot(botToken, new CrmBot(botToken, commands, authorization));
            System.out.println("Бот запущен");
            Thread.currentThread().join();
        }
    }
}
