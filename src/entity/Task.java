package entity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Task {
    private int id;
    private String title;
    private String description;
    private LocalDateTime deadline;
    private String priority;
    private String category;
    private String status;
    private String recurring = "NONE";

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public Task() {}

    public Task(String title, String description, LocalDateTime deadline, String priority, String category) {
        this.title = title;
        this.description = description;
        this.deadline = deadline;
        this.priority = priority;
        this.category = category;
        this.status = "PENDING";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDeadlineStr() {
        return deadline != null ? deadline.format(FMT) : "";
    }

    public String getPriorityLabel() {
        switch (priority) {
            case "HIGH":   return "!!!高";
            case "MEDIUM": return "!!中";
            case "LOW":    return "!低";
            default:       return priority;
        }
    }

    public String getRecurring() { return recurring; }
    public void setRecurring(String recurring) { this.recurring = recurring; }

    public String getRecurringLabel() {
        switch (recurring) {
            case "DAILY":   return "🔁每日";
            case "WEEKLY":  return "🔁每周";
            case "MONTHLY": return "🔁每月";
            default:        return "";
        }
    }

    public String getStatusLabel() {
        return "COMPLETED".equals(status) ? "[✓]" : "[ ]";
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":").append(id).append(",");
        sb.append("\"title\":\"").append(escapeJson(title)).append("\",");
        sb.append("\"description\":\"").append(escapeJson(description)).append("\",");
        sb.append("\"deadline\":\"").append(getDeadlineStr()).append("\",");
        sb.append("\"priority\":\"").append(priority).append("\",");
        sb.append("\"category\":\"").append(escapeJson(category)).append("\",");
        sb.append("\"status\":\"").append(status).append("\",");
        sb.append("\"recurring\":\"").append(recurring).append("\"");
        sb.append("}");
        return sb.toString();
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    @Override
    public String toString() {
        String rlabel = getRecurringLabel();
        String extra = rlabel.isEmpty() ? "" : " | " + rlabel;
        return String.format("[%d] %s %s | %s | %s | %s | %s%s",
                id, getStatusLabel(), title, getDeadlineStr(), getPriorityLabel(), category,
                description == null || description.isEmpty() ? "(无描述)" : description,
                extra);
    }
}
