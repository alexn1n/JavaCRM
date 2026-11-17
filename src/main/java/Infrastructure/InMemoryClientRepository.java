package Infrastructure;

import Domain.Client;
import Domain.IClientRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryClientRepository implements IClientRepository {
    private final Map<Long, Client> clients = new LinkedHashMap<>();
    private long nextId = 1;

    public InMemoryClientRepository() {
        add(new Client(0, "Иванов Иван", "+79990000001", "ivanov@example.com", "ул. Ленина, 12, кв. 12"));
        add(new Client(0, "Петрова Анна", "+79990000002", "petrova@example.com", "ул. Ленина, 5, кв. 34"));
        add(new Client(0, "Сидоров Олег", "+79990000003", "sidorov@example.com", "ул. СВО, 67, кв. 3"));
    }

    @Override
    public List<Client> findAll() {
        return new ArrayList<>(clients.values());
    }

    @Override
    public Client findById(long id) {
        return clients.get(id);
    }

    @Override
    public void add(Client client) {
        ensureUniqueContacts(client, null);
        client.setId(nextId++);
        clients.put(client.getId(), client);
    }

    @Override
    public void update(Client client) {
        if (!clients.containsKey(client.getId())) {
            throw new IllegalArgumentException("Клиент с id " + client.getId() + " не найден");
        }
        ensureUniqueContacts(client, client.getId());
        clients.put(client.getId(), client);
    }

    @Override
    public void delete(long id) {
        clients.remove(id);
    }

    private void ensureUniqueContacts(Client candidate, Long excludedId) {
        for (Client existing : clients.values()) {
            if (excludedId != null && existing.getId() == excludedId) {
                continue;
            }
            if (same(existing.getPhone(), candidate.getPhone())) {
                throw new IllegalArgumentException("Клиент с таким номером телефона уже существует.\nОбновить текущие данные можно командой /update.");
            }
            if (same(existing.getEmail(), candidate.getEmail())) {
                throw new IllegalArgumentException("Клиент с таким email уже существует.\nОбновить текущие данные можно командой /update.");
            }
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private boolean same(String first, String second) {
        return hasText(first) && hasText(second)
                && first.trim().equalsIgnoreCase(second.trim());
    }
}
