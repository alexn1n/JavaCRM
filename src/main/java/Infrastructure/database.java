package Infrastructure;

import java.sql.*;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

public class database implements Idatabase {

    private final String url =
            "jdbc:postgresql://localhost:5432/javacrm";

    private final String user = "crm";

    private final String password =
            System.getenv("DB_PASSWORD");

    @Override
    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    @Override
    public void initialize() {
        try (InputStream input =
                     getClass().getResourceAsStream("/schema.sql");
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

    @Override
    public void setDate(PreparedStatement statement, int index,
                        LocalDate date) throws SQLException {
        statement.setObject(index, date);
    }

    @Override
    public LocalDate getDate(ResultSet result, String column)
            throws SQLException {
        return result.getObject(column, LocalDate.class);
    }
}