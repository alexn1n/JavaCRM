package Bot;

import Bot.Commands.Client.ListClients;
import Bot.Commands.Admin.AddUser;
import Bot.Commands.Admin.AddAdmin;
import Bot.Commands.Admin.DeleteUser;
import Bot.Commands.Admin.DeleteAdmin;
import Bot.Commands.Admin.ListUsers;
import Bot.Commands.Client.AddClient;
import Bot.Commands.Client.DeleteClient;
import Bot.Commands.Client.GetClient;
import Bot.Commands.Client.SearchClientByAddress;
import Bot.Commands.Client.SearchClientByEmail;
import Bot.Commands.Client.SearchClientByFullName;
import Bot.Commands.Client.SearchClientByPhone;
import Bot.Commands.Client.UpdateClient;
import Bot.Commands.Projects.CreateProject;
import Bot.Commands.Projects.DeleteProject;
import Bot.Commands.Projects.GetProject;
import Bot.Commands.Projects.ListProjects;
import Bot.Commands.Projects.UpdateProject;
import Bot.Commands.Projects.UpdateStatus;
import Bot.Commands.Task.AddTask;
import Bot.Commands.Task.AssignTask;
import Bot.Commands.Task.ChangeTaskStatus;
import Bot.Commands.Task.DeleteTask;
import Bot.Commands.Tracking.GetMyTasks;
import Bot.Commands.Tracking.GetOverdueTasks;
import Bot.Commands.Tracking.GetProjectProgress;
import Bot.Commands.Task.ListTasks;
import Bot.Commands.Task.UpdateTask;
import Bot.Commands.ICommandHandler;
import Bot.Commands.HelpCommand;
import Bot.Commands.StartCommand;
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

import java.util.ArrayList;
import java.util.List;

public class Main {
    public static List<ICommandHandler> createCommands(ClientService clientService, ProjectService projectService,
                                                       TaskService taskService, BotAuthorization authorization) {
        List<ICommandHandler> commands = new ArrayList<>();

        commands.add(new ListClients(clientService));
        commands.add(new AddClient(clientService));
        commands.add(new UpdateClient(clientService));
        commands.add(new GetClient(clientService));
        commands.add(new DeleteClient(clientService));
        commands.add(new SearchClientByAddress(clientService));
        commands.add(new SearchClientByFullName(clientService));
        commands.add(new SearchClientByPhone(clientService));
        commands.add(new SearchClientByEmail(clientService));
        commands.add(new CreateProject(projectService, clientService));
        commands.add(new UpdateProject(projectService));
        commands.add(new UpdateStatus(projectService));
        commands.add(new GetProject(projectService));
        commands.add(new ListProjects(projectService));
        commands.add(new DeleteProject(projectService));
        commands.add(new AddTask(taskService));
        commands.add(new AssignTask(taskService));
        commands.add(new DeleteTask(taskService));
        commands.add(new UpdateTask(taskService));
        commands.add(new ListTasks(taskService));
        commands.add(new ChangeTaskStatus(taskService));
        commands.add(new GetProjectProgress(taskService));
        commands.add(new GetOverdueTasks(taskService));
        commands.add(new GetMyTasks(taskService));
        commands.add(new AddUser(authorization));
        commands.add(new AddAdmin(authorization));
        commands.add(new DeleteUser(authorization));
        commands.add(new DeleteAdmin(authorization));
        commands.add(new ListUsers(authorization));
        commands.add(new HelpCommand(List.copyOf(commands), authorization));
        commands.add(new StartCommand(List.copyOf(commands), authorization));

        return commands;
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
