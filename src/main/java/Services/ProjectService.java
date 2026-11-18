package Services;

import Domain.IProjectRepository;
import Domain.Project;
import Domain.ProjectStatus;

import java.util.ArrayList;
import java.util.List;

public class ProjectService {
    private final IProjectRepository projectRepository;

    public ProjectService(IProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public List<Project> getAll() {
        return projectRepository.findAll();
    }

    public Project getById(long id) {
        Project project = projectRepository.findById(id);
        if (project == null) {
            throw new IllegalArgumentException("Проект с id " + id + " не найден");
        }
        return project;
    }

    public Project add(String name, String description) {
        return add(name, description, ProjectStatus.PLANNED, List.of());
    }

    public Project add(String name, String description, ProjectStatus status, List<Long> clientIds) {
        requireName(name);
        Project project = new Project(0, name.trim(), description == null ? "" : description.trim());
        project.setStatus(status == null ? ProjectStatus.PLANNED : status);
        project.setClientIds(new ArrayList<>(clientIds == null ? List.of() : clientIds));
        projectRepository.add(project);
        return project;
    }

    public void update(long id, String name, String description, ProjectStatus status) {
        requireName(name);
        Project project = getById(id);
        project.setName(name.trim());
        project.setDescription(description == null ? "" : description.trim());
        project.setStatus(status);
        projectRepository.update(project);
    }

    public void updateStatus(long id, ProjectStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Статус проекта не может быть пустым");
        }
        Project project = getById(id);
        project.setStatus(status);
        projectRepository.update(project);
    }

    public void delete(long id) {
        getById(id);
        projectRepository.delete(id);
    }

    private void requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название проекта не может быть пустым");
        }
    }
}
