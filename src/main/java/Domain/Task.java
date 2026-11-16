package Domain;

import java.time.LocalDate;

public class Task {
    private long id;
    private long projectId;
    private String title;
    private TaskStatus status = TaskStatus.TODO;
    private String assignee;
    private LocalDate dueDate;

    public Task() {
    }

    public Task(long id, long projectId, String title) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getProjectId() { return projectId; }
    public void setProjectId(long projectId) { this.projectId = projectId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
}
