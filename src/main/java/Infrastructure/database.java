package Infrastructure;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Statement;

public class database {

    private final String url = "jdbc:postgresql://localhost:5432/javacrm";
    private final String user = "crm";
    private final String password = System.getenv("DB_PASSWORD");

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
    public void initialize() {
        try (InputStream input = getClass().getResourceAsStream("/schema.sql");
             Connection connection = connect();
             Statement statement = connection.createStatement()) {
            if (input == null) {
                throw new IOException("файла schema.sql нет");
            }
            String sql = new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );
            statement.execute(sql);
        } catch (SQLException | IOException e) {
            throw new RuntimeException(e);
        }
    }
}
