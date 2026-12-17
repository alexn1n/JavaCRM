package Infrastructure;

import java.sql.*;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.sqlite.SQLiteConfig;

public class SQLiteDatabase implements Idatabase {

    private final String url = "jdbc:sqlite:javacrm.db";

    @Override
    public Connection connect() throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);

        return DriverManager.getConnection(
                url, config.toProperties()
        );
    }

    @Override
    public void initialize() {
        try (InputStream input =
                     getClass().getResourceAsStream("/schema-sqlite.sql");
             Connection connection = connect();
             Statement statement = connection.createStatement()) {

            if (input == null) {
                throw new IOException("файла schema-sqlite.sql нет");
            }

            String sql = new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );

            for (String query : sql.split(";")) {
                if (!query.isBlank()) {
                    statement.execute(query);
                }
            }

        } catch (SQLException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void setDate(PreparedStatement statement, int index,
                        LocalDate date) throws SQLException {
        statement.setString(
                index, date == null ? null : date.toString()
        );
    }

    @Override
    public LocalDate getDate(ResultSet result, String column)
            throws SQLException {
        String date = result.getString(column);

        return date == null ? null : LocalDate.parse(date);
    }
}