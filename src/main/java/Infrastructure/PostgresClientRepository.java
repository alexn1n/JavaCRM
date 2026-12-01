package Infrastructure;
import java.util.ArrayList;
import Domain.Client;
import Domain.IClientRepository;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
public class PostgresClientRepository implements IClientRepository{
    private final database db;
    public PostgresClientRepository(database db){
        this.db = db;
    }

    @Override
    public List<Client> findAll(){
        List<Client> clients = new ArrayList<>();
        String sql = "SELECT * FROM clients ORDER BY id";
        try (Connection connection = db.connect();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Client client = new Client(
                        result.getLong("id"),
                        result.getString("full_name"),
                        result.getString("phone"),
                        result.getString("email"),
                        result.getString("address")
                );
                clients.add(client);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return clients;
        }

    @Override
    public Client findById(long id){
        String sql = "SELECT * FROM clients WHERE id = ?";
        try (Connection connection = db.connect();
             PreparedStatement statement = connection.prepareStatement(sql)){
             statement.setLong(1, id);
             try(ResultSet result = statement.executeQuery()){
                 if (result.next()){
                     return new Client(
                             result.getLong("id"),
                             result.getString("full_name"),
                             result.getString("phone"),
                             result.getString("email"),
                             result.getString("address")
                     );
                 }
             }
        } catch (SQLException e){
            throw new RuntimeException(e);
        }
        return null;
    }

    @Override
    public void add(Client client){
        ensureUniqueContacts(client, null);

        String sql = "INSERT INTO clients (full_name, phone, email, address) VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection connection = db.connect();
            PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setString(1, client.getFullName());
            statement.setString(2, client.getPhone());
            statement.setString(3, client.getEmail());
            statement.setString(4, client.getAddress());
            try (ResultSet result = statement.executeQuery()){
                if (result.next()){
                    client.setId(result.getLong("id"));
                }
            }
        } catch (SQLException e){
            throw new RuntimeException(e);
        }
    }

    @Override
    public void update(Client client){
        ensureUniqueContacts(client, client.getId());

        String sql = "UPDATE clients SET full_name = ?, phone = ?, email = ?, address = ? WHERE id = ?";
        try (Connection connection = db.connect();
             PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setString(1, client.getFullName());
            statement.setString(2, client.getPhone());
            statement.setString(3, client.getEmail());
            statement.setString(4, client.getAddress());
            statement.setLong(5, client.getId());
            statement.executeUpdate();
        } catch (SQLException e){
            throw new RuntimeException(e);
        }
    }

    @Override
    public void delete(long id){
        String sql = "DELETE FROM clients WHERE id = ?";
        try(Connection connection = db.connect();
            PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e){
            throw new RuntimeException(e);
        }
    }
    private void ensureUniqueContacts(Client client, Long excludedId) {
        for (Client existing : findAll()) {
            if (excludedId != null && existing.getId() == excludedId) {
                continue;
            }
            if (same(existing.getPhone(), client.getPhone())) {
                throw new IllegalArgumentException("клиент с таким номером уже есть");
            }
            if (same(existing.getEmail(), client.getEmail())) {
                throw new IllegalArgumentException("клиент с таким email уже есть");
            }
        }
    }
    private boolean hasText(String value){
        return value != null && !value.isBlank();
    }
    private boolean same(String first, String second){
        return hasText(first) && hasText(second) && first.trim().equalsIgnoreCase(second.trim());
    }
}

