package Infrastructure;
import Domain.Task;
import Domain.TaskStatus;
import Domain.ITaskRepository;
import java.util.List;
import java.util.ArrayList;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JdbcTaskRepository implements ITaskRepository {

    private final Idatabase db;

    public JdbcTaskRepository(Idatabase db) {
        this.db = db;
    }

    @Override
    public List<Task> findAll() {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT * FROM tasks ORDER BY id";
        try (Connection connection = db.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Task task = new Task(
                        result.getLong("id"),
                        result.getLong("project_id"),
                        result.getString("title")
                );
                task.setStatus(TaskStatus.valueOf(result.getString("status")));
                task.setAssignee(result.getString("assignee"));
                task.setDueDate(db.getDate(result, "due_date"));
                tasks.add(task);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return tasks;
    }

    @Override
    public Task findById(long id) {
        String sql = "SELECT * FROM tasks WHERE id = ?";
        try (Connection connection = db.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    Task task = new Task(
                            result.getLong("id"),
                            result.getLong("project_id"),
                            result.getString("title")
                    );
                    task.setStatus(TaskStatus.valueOf(result.getString("status")));
                    task.setAssignee(result.getString("assignee"));
                    task.setDueDate(db.getDate(result, "due_date"));
                    return task;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return null;
    }

    @Override
    public void add(Task task) {
        String sql = "INSERT INTO tasks (project_id, title, status, assignee, due_date) VALUES (?, ?, ?, ?, ?) RETURNING id";
        try (Connection connection = db.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, task.getProjectId());
            statement.setString(2, task.getTitle());
            statement.setString(3, task.getStatus().name());
            statement.setString(4, task.getAssignee());
            db.setDate(statement, 5, task.getDueDate());
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    task.setId(result.getLong("id"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void update(Task task) {
        String sql = "UPDATE tasks SET project_id = ?, title = ?, status = ?, assignee = ?, due_date = ? WHERE id = ?";
        try (Connection connection = db.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, task.getProjectId());
            statement.setString(2, task.getTitle());
            statement.setString(3, task.getStatus().name());
            statement.setString(4, task.getAssignee());
            db.setDate(statement, 5, task.getDueDate());
            statement.setLong(6, task.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void delete(long id) {
        String sql = "DELETE FROM tasks WHERE id = ?";
        try(Connection connection = db.connect();
            PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setLong(1, id);
            statement.executeUpdate();
        }catch (SQLException e){
            throw new RuntimeException(e);
        }
    }
}