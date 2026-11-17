package Domain;

import java.util.List;

public interface IProjectRepository {
    List<Project> findAll();
    Project findById(long id);
    void add(Project project);
    void update(Project project);
    void delete(long id);
}
