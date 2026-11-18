package Services;

import Domain.Client;
import Domain.IClientRepository;

import java.util.List;

public class ClientService {
    private final IClientRepository clientRepository;

    public ClientService(IClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    public List<Client> getAll() {
        return clientRepository.findAll();
    }

    public Client getById(long id) {
        Client client = clientRepository.findById(id);
        if (client == null) {
            throw new IllegalArgumentException("Клиент с id " + id + " не найден");
        }
        return client;
    }

    public Client add(String fullName, String phone, String email, String address) {
        requireFullName(fullName);
        Client client = new Client(0, fullName.trim(), phone, email, address);
        clientRepository.add(client);
        return client;
    }

    public void update(long id, String fullName, String phone, String email, String address) {
        requireFullName(fullName);
        Client client = getById(id);
        client.setFullName(fullName.trim());
        client.setPhone(phone);
        client.setEmail(email);
        client.setAddress(address);
        clientRepository.update(client);
    }

    public void delete(long id) {
        getById(id);
        clientRepository.delete(id);
    }

    private void requireFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("ФИО клиента не может быть пустым");
        }
    }
}
