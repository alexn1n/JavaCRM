package Services;

import Domain.ITaskRepository;
import Domain.Task;
import Domain.TaskStatus;

import java.time.LocalDate;
import java.util.List;

public class TaskService {
    private final ITaskRepository taskRepository;
    private final ProjectService projectService;

    public TaskService(ITaskRepository taskRepository, ProjectService projectService) {
        this.taskRepository = taskRepository;
        this.projectService = projectService;
    }

    public List<Task> getAll() { return taskRepository.findAll(); }

    public List<Task> getByProjectId(long projectId) {
        projectService.getById(projectId);
        return taskRepository.findAll().stream().filter(task -> task.getProjectId() == projectId).toList();
    }

    public int getProjectProgress(long projectId) {
        List<Task> projectTasks = getByProjectId(projectId);
        if (projectTasks.isEmpty()) return 0;
        long completed = projectTasks.stream().filter(task -> task.getStatus() == TaskStatus.DONE).count();
        return (int) Math.round(completed * 100.0 / projectTasks.size());
    }

    public List<Task> getOverdueTasks() {
        LocalDate today = LocalDate.now();
        return taskRepository.findAll().stream()
                .filter(task -> task.getDueDate() != null)
                .filter(task -> task.getDueDate().isBefore(today))
                .filter(task -> task.getStatus() != TaskStatus.DONE)
                .toList();
    }

    public List<Task> getMyTasks(long userId) {
        String userIdText = Long.toString(userId);
        return getAll().stream()
                .filter(task -> userIdText.equals(task.getAssignee()))
                .toList();
    }

    public List<Task> getMyTasks(long userId, String username) {
        String userIdText = Long.toString(userId);
        String normalizedUsername = normalizeUsername(username);
        return taskRepository.findAll().stream()
                .filter(task -> userIdText.equals(task.getAssignee())
                        || (normalizedUsername != null
                        && normalizedUsername.equals(normalizeUsername(task.getAssignee()))))
                .toList();
    }

    private String normalizeUsername(String username) {
        if (username == null || username.isBlank()) return null;
        String normalized = username.trim();
        if (normalized.startsWith("@")) normalized = normalized.substring(1);
        return normalized.isBlank() ? null : normalized.toLowerCase(java.util.Locale.ROOT);
    }

    public Task getById(long id) {
        Task task = taskRepository.findById(id);
        if (task == null) throw new IllegalArgumentException("Задача с id " + id + " не найдена");
        return task;
    }

    public Task add(long projectId, String title, String assignee, LocalDate dueDate) {
        projectService.getById(projectId);
        requireTitle(title);
        Task task = new Task(0, projectId, title.trim());
        task.setAssignee(blankToNull(assignee));
        task.setDueDate(dueDate);
        taskRepository.add(task);
        return task;
    }

    public void update(long id, String title, String assignee, LocalDate dueDate) {
        requireTitle(title);
        Task task = getById(id);
        task.setTitle(title.trim());
        task.setAssignee(blankToNull(assignee));
        task.setDueDate(dueDate);
        taskRepository.update(task);
    }

    public void changeStatus(long id, TaskStatus status) {
        if (status == null) throw new IllegalArgumentException("Статус задачи не может быть пустым");
        Task task = getById(id);
        task.setStatus(status);
        taskRepository.update(task);
    }

    public void assign(long id, String assignee) {
        Task task = getById(id);
        task.setAssignee(blankToNull(assignee));
        taskRepository.update(task);
    }

    public void delete(long id) {
        getById(id);
        taskRepository.delete(id);
    }

    private void requireTitle(String title) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Название задачи не может быть пустым");
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
