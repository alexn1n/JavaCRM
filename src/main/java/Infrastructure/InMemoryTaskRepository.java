package Infrastructure;

import Domain.ITaskRepository;
import Domain.Task;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryTaskRepository implements ITaskRepository {
    private final Map<Long, Task> tasks = new LinkedHashMap<>();
    private long nextId = 1;

    @Override public List<Task> findAll() { return new ArrayList<>(tasks.values()); }
    @Override public Task findById(long id) { return tasks.get(id); }

    @Override public void add(Task task) {
        task.setId(nextId++);
        tasks.put(task.getId(), task);
    }

    @Override public void update(Task task) {
        if (!tasks.containsKey(task.getId())) {
            throw new IllegalArgumentException("Задача с id " + task.getId() + " не найдена");
        }
        tasks.put(task.getId(), task);
    }

    @Override public void delete(long id) { tasks.remove(id); }
}
