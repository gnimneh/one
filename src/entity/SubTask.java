package entity;

public class SubTask {
    private int id;
    private int taskId;
    private String title;
    private String status;

    public SubTask() {}

    public SubTask(int taskId, String title) {
        this.taskId = taskId;
        this.title = title;
        this.status = "PENDING";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getTaskId() { return taskId; }
    public void setTaskId(int taskId) { this.taskId = taskId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String toJson() {
        return "{\"id\":" + id + ",\"taskId\":" + taskId +
               ",\"title\":\"" + escape(title) + "\",\"status\":\"" + status + "\"}";
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
