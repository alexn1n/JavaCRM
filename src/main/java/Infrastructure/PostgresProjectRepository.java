package Infrastructure;
import Domain.Project;
import Domain.IProjectRepository;
import Domain.ProjectStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;

public class PostgresProjectRepository implements IProjectRepository{
    private final database db;
    public PostgresProjectRepository(database db){
        this.db = db;
    }

    @Override
    public List<Project> findAll(){
        List<Project> projects = new ArrayList<>();
        String sql = "SELECT * FROM projects ORDER BY id";
        try (Connection connection = db.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()){
            while (result.next()){
                Project project = new Project(
                        result.getLong("id"),
                        result.getString("name"),
                        result.getString("description"));
                project.setStatus(ProjectStatus.valueOf(result.getString("status")));
                project.setClientIds(findClientIds(connection, project.getId()));
                projects.add(project);
            }
    } catch (SQLException e){
            throw new RuntimeException(e);
        }
        return projects;
    }

    @Override
    public Project findById(long id){
        String sql = "SELECT * FROM projects WHERE id = ?";
        try(Connection connection = db.connect();
            PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setLong(1, id);
            try(ResultSet result = statement.executeQuery()){
                if(result.next()){
                    Project project = new Project(
                            result.getLong("id"),
                            result.getString("name"),
                            result.getString("description"));
                    project.setStatus(ProjectStatus.valueOf(result.getString("status")));
                    project.setClientIds(findClientIds(connection,project.getId()));
                    return project;
                }
            }
        } catch (SQLException e){
            throw new RuntimeException(e);
        }
        return null;
    }

    @Override
    public void add(Project project){
        String sql = "INSERT INTO projects (name, description, status) VALUES (?, ?, ?) RETURNING id";
        String linkSql = "INSERT INTO project_clients (project_id, client_id) VALUES (?, ?)";
        try (Connection connection = db.connect()){
            connection.setAutoCommit(false);
            try{
                long projectId;
                try (PreparedStatement statement = connection.prepareStatement(sql)){
                    statement.setString(1, project.getName());
                    statement.setString(2, project.getDescription());
                    statement.setString(3, project.getStatus().name());
                    try (ResultSet result = statement.executeQuery()){
                        if (result.next()){
                            projectId = result.getLong("id");
                        }else{
                            throw new SQLException("id проекта не найден");
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(linkSql)){
                    for (Long clientId : project.getClientIds()){
                        statement.setLong(1, projectId);
                        statement.setLong(2, clientId);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
                project.setId(projectId);
            } catch (SQLException | RuntimeException e){
                connection.rollback();
                throw e;
            }
        } catch (SQLException e){
            throw new RuntimeException(e);
        }
    }

    @Override
    public void update(Project project){
        String sql = "UPDATE projects SET name = ?, description = ?, status = ? WHERE id = ?";
        String deleteSql = "DELETE FROM project_clients WHERE project_id = ?";
        String linkSql = "INSERT INTO project_clients (project_id, client_id) VALUES (?, ?)";
        try (Connection connection = db.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, project.getName());
                    statement.setString(2, project.getDescription());
                    statement.setString(3, project.getStatus().name());
                    statement.setLong(4, project.getId());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
                    statement.setLong(1, project.getId());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(linkSql)) {
                    for (Long clientId : project.getClientIds()) {
                        statement.setLong(1, project.getId());
                        statement.setLong(2, clientId);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void delete(long id){
        String sql = "DELETE FROM projects WHERE id = ?";
        try(Connection connection = db.connect();
            PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e){
            throw new RuntimeException(e);
        }
    }

    private List<Long> findClientIds(Connection connection, long projectId)
            throws SQLException {
        List<Long> clientIds = new ArrayList<>();
        String sql = "SELECT client_id FROM project_clients WHERE project_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, projectId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    clientIds.add(result.getLong("client_id"));
                }
            }
        }

        return clientIds;
    }
}
