package Domain;

import java.util.List;

public interface IClientRepository {
    List<Client> findAll();

    Client findById(long id);

    void add(Client client);

    void update(Client client);

    void delete(long id);
}
