package Infrastructure;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public interface Idatabase {

    Connection connect() throws SQLException;

    void initialize();

    void setDate(PreparedStatement statement, int index,
                 LocalDate date) throws SQLException;

    LocalDate getDate(ResultSet result, String column)
            throws SQLException;
}