package Domain;

import java.util.List;

public interface ITaskRepository {
    List<Task> findAll();
    Task findById(long id);
    void add(Task task);
    void update(Task task);
    void delete(long id);
}
