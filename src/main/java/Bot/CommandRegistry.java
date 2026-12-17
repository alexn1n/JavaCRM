package Bot;

import Bot.Commands.HelpCommand;
import Bot.Commands.ICommandHandler;
import Bot.Commands.StartCommand;
import Bot.Security.BotAuthorization;
import Services.ClientService;
import Services.ProjectService;
import Services.TaskService;
import io.github.classgraph.ClassGraph;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class CommandRegistry {
    private CommandRegistry() {}

    static List<ICommandHandler> createCommands(ClientService clientService, ProjectService projectService,
                                                TaskService taskService, BotAuthorization authorization)
            throws ReflectiveOperationException {
        Map<Class<?>, Object> dependencies = Map.of(
                ClientService.class, clientService,
                ProjectService.class, projectService,
                TaskService.class, taskService,
                BotAuthorization.class, authorization
        );
        List<ICommandHandler> commands = new ArrayList<>();
        try (var scan = new ClassGraph().enableClassInfo().ignoreClassVisibility()
                .acceptPackages("Bot.Commands").scan()) {
            var handlers = scan.getClassesImplementing(ICommandHandler.class)
                    .filter(info -> info.isPublic() && !info.isAbstract() && !info.isInnerClass())
                    .loadClasses(ICommandHandler.class);
            for (Class<? extends ICommandHandler> handler : handlers) {
                if (handler != HelpCommand.class && handler != StartCommand.class) {
                    commands.add(instantiate(handler, dependencies));
                }
            }
        }

        commands.add(new HelpCommand(List.copyOf(commands), authorization));
        commands.add(new StartCommand(List.copyOf(commands), authorization));
        return commands;
    }

    private static ICommandHandler instantiate(Class<? extends ICommandHandler> type, Map<Class<?>, Object> dependencies)
            throws ReflectiveOperationException {
        Constructor<?>[] constructors = type.getConstructors();
        if (constructors.length != 1) {
            throw new IllegalStateException(type.getName() + " must have one public constructor");
        }

        Constructor<?> constructor = constructors[0];
        Class<?>[] parameterTypes = constructor.getParameterTypes();
        Object[] arguments = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++) {
            arguments[i] = dependencies.get(parameterTypes[i]);
            if (arguments[i] == null) {
                throw new IllegalStateException("Missing dependency " + parameterTypes[i].getName()
                        + " for command " + type.getName());
            }
        }
        return type.cast(constructor.newInstance(arguments));
    }
}
