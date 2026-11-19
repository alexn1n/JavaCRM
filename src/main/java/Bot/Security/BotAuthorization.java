package Bot.Security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class BotAuthorization {
    private static final Set<String> USER_COMMANDS = Set.of(
            "/help", "/start",
            "/clients", "/get_client", "/search_address", "/search_name", "/search_phone", "/search_email",
            "/projects", "/get_project",
            "/tasks", "/project_progress", "/overdue_tasks", "/my_tasks"
    );

    private final Long superAdminId;
    private final String superAdminUsername;
    private final Set<Long> adminIds;
    private final Set<String> adminUsernames;
    private final Set<Long> userIds;
    private final Set<String> userUsernames;
    private final Set<Long> addedAdminIds = ConcurrentHashMap.newKeySet();
    private final Set<String> addedAdminUsernames = ConcurrentHashMap.newKeySet();
    private final Set<Long> addedUserIds = ConcurrentHashMap.newKeySet();
    private final Set<String> addedUsernames = ConcurrentHashMap.newKeySet();
    private final Set<Long> disabledAdminIds = ConcurrentHashMap.newKeySet();
    private final Set<String> disabledAdminUsernames = ConcurrentHashMap.newKeySet();
    private final Set<Long> disabledUserIds = ConcurrentHashMap.newKeySet();
    private final Set<String> disabledUsernames = ConcurrentHashMap.newKeySet();
    private final Path userRegistryFile;
    private final Path adminRegistryFile;
    private final Path disabledUserRegistryFile;
    private final Path disabledAdminRegistryFile;

    public BotAuthorization(String superAdmin, Set<Long> adminIds, Set<String> adminUsernames,
                            Set<Long> userIds, Set<String> userUsernames, Path userRegistryFile) {
        ParsedIdentity superIdentity = parseIdentity(superAdmin, "BOT_SUPER_ADMIN");
        this.superAdminId = superIdentity.id();
        this.superAdminUsername = superIdentity.username();
        this.adminIds = Set.copyOf(adminIds);
        this.adminUsernames = normalizeAll(adminUsernames);
        this.userIds = Set.copyOf(userIds);
        this.userUsernames = normalizeAll(userUsernames);
        this.userRegistryFile = userRegistryFile;
        this.adminRegistryFile = sibling(userRegistryFile, ".admins");
        this.disabledUserRegistryFile = sibling(userRegistryFile, ".disabled");
        this.disabledAdminRegistryFile = sibling(userRegistryFile, ".admins.disabled");
        loadRegistries();
    }

    public static BotAuthorization fromEnvironment() {
        IdentityEntries admins = parseEntries(System.getenv("BOT_ADMIN_IDS"), "BOT_ADMIN_IDS");
        IdentityEntries users = parseEntries(System.getenv("BOT_USER_IDS"), "BOT_USER_IDS");
        String superAdmin = System.getenv("BOT_SUPER_ADMIN");
        if (superAdmin == null || superAdmin.isBlank()) {
            throw new IllegalStateException("Укажите ID или username абсолютного администратора в BOT_SUPER_ADMIN");
        }
        String configuredPath = System.getenv("BOT_USER_REGISTRY_FILE");
        Path registryPath = configuredPath == null || configuredPath.isBlank()
                ? Path.of(System.getProperty("user.home"), ".javacrm", "users.txt")
                : Path.of(configuredPath);
        return new BotAuthorization(superAdmin, admins.ids(), admins.usernames(),
                users.ids(), users.usernames(), registryPath);
    }

    public boolean isWhitelisted(Long userId, String username) {
        return roleOf(userId, username) != null;
    }

    public UserRole roleOf(Long userId, String username) {
        String normalizedUsername = normalizeUsername(username);
        if (matches(userId, normalizedUsername, superAdminId, superAdminUsername)) return UserRole.SUPER_ADMIN;

        boolean disabledAdmin = (userId != null && disabledAdminIds.contains(userId))
                || (normalizedUsername != null && disabledAdminUsernames.contains(normalizedUsername));
        if (!disabledAdmin && ((userId != null && (adminIds.contains(userId) || addedAdminIds.contains(userId)))
                || (normalizedUsername != null && (adminUsernames.contains(normalizedUsername)
                || addedAdminUsernames.contains(normalizedUsername))))) {
            return UserRole.ADMIN;
        }

        if ((userId != null && disabledUserIds.contains(userId))
                || (normalizedUsername != null && disabledUsernames.contains(normalizedUsername))) {
            return null;
        }
        if ((userId != null && (userIds.contains(userId) || addedUserIds.contains(userId)))
                || (normalizedUsername != null && (userUsernames.contains(normalizedUsername)
                || addedUsernames.contains(normalizedUsername)))) {
            return UserRole.USER;
        }
        return null;
    }

    public boolean canUse(Long userId, String username, String command) {
        UserRole role = roleOf(userId, username);
        return role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN
                || (role == UserRole.USER && USER_COMMANDS.contains(command));
    }

    public List<WhitelistedUser> getWhitelistedUsers() {
        List<WhitelistedUser> result = new ArrayList<>();
        result.add(new WhitelistedUser(identity(superAdminId, superAdminUsername), UserRole.SUPER_ADMIN));

        Set<Long> allAdminIds = new HashSet<>(adminIds);
        allAdminIds.addAll(addedAdminIds);
        allAdminIds.removeAll(disabledAdminIds);
        if (superAdminId != null) allAdminIds.remove(superAdminId);
        Set<String> allAdminUsernames = new HashSet<>(adminUsernames);
        allAdminUsernames.addAll(addedAdminUsernames);
        allAdminUsernames.removeAll(disabledAdminUsernames);
        if (superAdminUsername != null) allAdminUsernames.remove(superAdminUsername);
        addEntries(result, allAdminIds, allAdminUsernames, UserRole.ADMIN);

        Set<Long> allUserIds = new HashSet<>(userIds);
        allUserIds.addAll(addedUserIds);
        allUserIds.removeAll(allAdminIds);
        allUserIds.removeAll(disabledUserIds);
        if (superAdminId != null) allUserIds.remove(superAdminId);
        Set<String> allUsernames = new HashSet<>(userUsernames);
        allUsernames.addAll(addedUsernames);
        allUsernames.removeAll(allAdminUsernames);
        allUsernames.removeAll(disabledUsernames);
        if (superAdminUsername != null) allUsernames.remove(superAdminUsername);
        addEntries(result, allUserIds, allUsernames, UserRole.USER);
        return result.stream().sorted((a, b) -> {
            int roleOrder = a.role().compareTo(b.role());
            return roleOrder != 0 ? roleOrder : a.identity().compareToIgnoreCase(b.identity());
        }).toList();
    }

    public synchronized boolean addUser(String identity) {
        ParsedIdentity parsed = parseIdentity(identity, "ID или username пользователя");
        if (roleOf(parsed.id(), parsed.username()) != null) return false;
        removeDisabled(parsed, false);
        append(userRegistryFile, identity(parsed));
        addParsed(parsed, addedUserIds, addedUsernames);
        return true;
    }

    public synchronized boolean addAdmin(String identity) {
        ParsedIdentity parsed = parseIdentity(identity, "ID или username администратора");
        if (matches(parsed.id(), parsed.username(), superAdminId, superAdminUsername)) {
            throw new IllegalArgumentException("Этот пользователь уже является абсолютным администратором");
        }
        if (roleOf(parsed.id(), parsed.username()) == UserRole.ADMIN) return false;
        removeDisabled(parsed, true);
        append(adminRegistryFile, identity(parsed));
        addParsed(parsed, addedAdminIds, addedAdminUsernames);
        return true;
    }

    public synchronized boolean removeUser(String identity) {
        ParsedIdentity parsed = parseIdentity(identity, "ID или username пользователя");
        if (matches(parsed.id(), parsed.username(), superAdminId, superAdminUsername)) {
            throw new IllegalArgumentException("Нельзя удалить абсолютного администратора");
        }
        if (roleOf(parsed.id(), parsed.username()) != UserRole.USER) {
            if (roleOf(parsed.id(), parsed.username()) == UserRole.ADMIN) {
                throw new IllegalArgumentException("Сначала снимите права администратора командой /delete_admin");
            }
            return false;
        }
        append(disabledUserRegistryFile, identity(parsed));
        addParsed(parsed, disabledUserIds, disabledUsernames);
        return true;
    }

    public synchronized boolean removeAdmin(String identity) {
        ParsedIdentity parsed = parseIdentity(identity, "ID или username администратора");
        if (matches(parsed.id(), parsed.username(), superAdminId, superAdminUsername)) {
            throw new IllegalArgumentException("Нельзя удалить абсолютного администратора");
        }
        if (roleOf(parsed.id(), parsed.username()) != UserRole.ADMIN) return false;
        append(disabledAdminRegistryFile, identity(parsed));
        addParsed(parsed, disabledAdminIds, disabledAdminUsernames);
        return true;
    }

    private void loadRegistries() {
        try {
            loadEntries(userRegistryFile, "реестр пользователей", addedUserIds, addedUsernames);
            loadEntries(adminRegistryFile, "реестр администраторов", addedAdminIds, addedAdminUsernames);
            loadEntries(disabledUserRegistryFile, "реестр удалённых пользователей", disabledUserIds, disabledUsernames);
            loadEntries(disabledAdminRegistryFile, "реестр снятых администраторов", disabledAdminIds, disabledAdminUsernames);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать реестры пользователей", e);
        }
    }

    private void loadEntries(Path path, String source, Set<Long> ids, Set<String> usernames) throws IOException {
        if (!Files.exists(path)) return;
        for (String line : Files.readAllLines(path)) {
            if (line.isBlank()) continue;
            addParsed(parseIdentity(line, source), ids, usernames);
        }
    }

    private void removeDisabled(ParsedIdentity parsed, boolean admin) {
        Path path = admin ? disabledAdminRegistryFile : disabledUserRegistryFile;
        Set<Long> ids = admin ? disabledAdminIds : disabledUserIds;
        Set<String> usernames = admin ? disabledAdminUsernames : disabledUsernames;
        if (parsed.id() != null) ids.remove(parsed.id());
        else usernames.remove(parsed.username());
        rewriteWithout(path, identity(parsed));
    }

    private void rewriteWithout(Path path, String identity) {
        if (!Files.exists(path)) return;
        try {
            List<String> remaining = Files.readAllLines(path).stream()
                    .filter(line -> !line.trim().equalsIgnoreCase(identity))
                    .toList();
            Files.write(path, remaining, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось обновить реестр: " + path, e);
        }
    }

    private void append(Path path, String value) {
        try {
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(path, value + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сохранить реестр: " + path, e);
        }
    }

    private static IdentityEntries parseEntries(String raw, String variableName) {
        Set<Long> ids = new HashSet<>();
        Set<String> usernames = new HashSet<>();
        if (raw == null || raw.isBlank()) return new IdentityEntries(ids, usernames);
        Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .forEach(value -> addParsed(parseIdentity(value, variableName), ids, usernames));
        return new IdentityEntries(ids, usernames);
    }

    private static ParsedIdentity parseIdentity(String value, String sourceName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(sourceName + " не может быть пустым");
        }
        String identity = value.trim();
        try {
            long id = Long.parseLong(identity);
            if (id <= 0) throw new IllegalArgumentException(sourceName + " содержит некорректный Telegram ID");
            return new ParsedIdentity(id, null);
        } catch (NumberFormatException ignored) {
            String username = normalizeUsername(identity);
            if (username == null || !username.matches("[A-Za-z0-9_]+")) {
                throw new IllegalArgumentException(sourceName + " должен быть Telegram ID или username (@nick или nick)");
            }
            return new ParsedIdentity(null, username);
        }
    }

    private static void addParsed(ParsedIdentity parsed, Set<Long> ids, Set<String> usernames) {
        if (parsed.id() != null) ids.add(parsed.id());
        else usernames.add(parsed.username());
    }

    private void addEntries(List<WhitelistedUser> result, Set<Long> ids, Set<String> usernames, UserRole role) {
        ids.forEach(id -> result.add(new WhitelistedUser(id.toString(), role)));
        usernames.forEach(username -> result.add(new WhitelistedUser("@" + username, role)));
    }

    private static Path sibling(Path path, String suffix) {
        return path.resolveSibling(path.getFileName() + suffix);
    }

    private static boolean matches(Long userId, String username, Long configuredId, String configuredUsername) {
        return (configuredId != null && configuredId.equals(userId))
                || (configuredUsername != null && configuredUsername.equals(username));
    }

    private static String identity(ParsedIdentity parsed) {
        return parsed.id() == null ? parsed.username() : parsed.id().toString();
    }

    private static String identity(Long id, String username) {
        return id == null ? "@" + username : id.toString();
    }

    private static Set<String> normalizeAll(Set<String> usernames) {
        Set<String> normalized = new HashSet<>();
        for (String username : usernames) {
            String value = normalizeUsername(username);
            if (value != null) normalized.add(value);
        }
        return Set.copyOf(normalized);
    }

    private static String normalizeUsername(String username) {
        if (username == null || username.isBlank()) return null;
        String normalized = username.trim();
        if (normalized.startsWith("@")) normalized = normalized.substring(1);
        return normalized.isBlank() ? null : normalized.toLowerCase(Locale.ROOT);
    }

    private record IdentityEntries(Set<Long> ids, Set<String> usernames) {}
    private record ParsedIdentity(Long id, String username) {}
}
