package Infrastructure;

import Domain.IProjectRepository;
import Domain.Project;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryProjectRepository implements IProjectRepository {
    private final Map<Long, Project> projects = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public List<Project> findAll() {
        return new ArrayList<>(projects.values());
    }

    @Override
    public Project findById(long id) {
        return projects.get(id);
    }

    @Override
    public void add(Project project) {
        project.setId(nextId++);
        projects.put(project.getId(), project);
    }

    @Override
    public void update(Project project) {
        if (!projects.containsKey(project.getId())) {
            throw new IllegalArgumentException("Проект с id " + project.getId() + " не найден");
        }
        projects.put(project.getId(), project);
    }

    @Override
    public void delete(long id) {
        projects.remove(id);
    }
}
