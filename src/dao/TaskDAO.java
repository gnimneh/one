package dao;

import app.Config;
import entity.Task;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TaskDAO {
    private static String url() { return Config.DB_URL; }
    private static String user() { return Config.DB_USER; }
    private static String password() { return Config.DB_PASSWORD; }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url(), user(), password());
    }

    public void initTable() {
        String createSql = "CREATE TABLE IF NOT EXISTS tasks (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "title VARCHAR(200) NOT NULL, " +
                "description TEXT, " +
                "deadline DATETIME NOT NULL, " +
                "priority ENUM('HIGH','MEDIUM','LOW') DEFAULT 'MEDIUM', " +
                "category VARCHAR(50) DEFAULT '默认', " +
                "status ENUM('PENDING','COMPLETED') DEFAULT 'PENDING', " +
                "recurring ENUM('NONE','DAILY','WEEKLY','MONTHLY') DEFAULT 'NONE', " +
                "created_at DATETIME, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ")";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(createSql);
            System.out.println("[OK] 数据库表已就绪");
        } catch (SQLException e) {
            System.err.println("[FATAL] 建表失败: " + e.getMessage());
            return;
        }
        // 兼容旧表：补充 recurring 列（表已存在但缺少该列时）
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("ALTER TABLE tasks ADD COLUMN recurring ENUM('NONE','DAILY','WEEKLY','MONTHLY') DEFAULT 'NONE'");
        } catch (SQLException ignored) {
            // 列已存在则忽略
        }
    }

    public List<Task> getTodayTasks() {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE DATE(deadline) = CURDATE() AND status = 'PENDING' ORDER BY priority DESC, deadline ASC";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("[ERROR] 查询今日任务失败: " + e.getMessage());
        }
        return list;
    }

    public List<Task> getAllTasks() {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks ORDER BY deadline ASC";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("[ERROR] 查询所有任务失败: " + e.getMessage());
        }
        return list;
    }

    public List<Task> getTasksByCategory(String category) {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE category = ? ORDER BY deadline ASC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] 按分类查询失败: " + e.getMessage());
        }
        return list;
    }

    public List<Task> getTasksByPriority(String priority) {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE priority = ? ORDER BY deadline ASC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, priority);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] 按优先级查询失败: " + e.getMessage());
        }
        return list;
    }

    public int addTask(Task task) {
        String sql = "INSERT INTO tasks (title, description, deadline, priority, category, recurring) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, task.getTitle());
            ps.setString(2, task.getDescription());
            ps.setTimestamp(3, Timestamp.valueOf(task.getDeadline()));
            ps.setString(4, task.getPriority());
            ps.setString(5, task.getCategory());
            ps.setString(6, task.getRecurring());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] 添加任务失败: " + e.getMessage());
        }
        return -1;
    }

    public boolean updateTask(Task task) {
        String sql = "UPDATE tasks SET title=?, description=?, deadline=?, priority=?, category=?, status=?, recurring=? WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, task.getTitle());
            ps.setString(2, task.getDescription());
            ps.setTimestamp(3, Timestamp.valueOf(task.getDeadline()));
            ps.setString(4, task.getPriority());
            ps.setString(5, task.getCategory());
            ps.setString(6, task.getStatus());
            ps.setString(7, task.getRecurring());
            ps.setInt(8, task.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] 更新任务失败: " + e.getMessage());
        }
        return false;
    }

    public boolean deleteTask(int id) {
        String sql = "DELETE FROM tasks WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] 删除任务失败: " + e.getMessage());
        }
        return false;
    }

    public boolean markComplete(int id) {
        Task task = getById(id);
        if (task == null) return false;
        String sql = "UPDATE tasks SET status='COMPLETED' WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() <= 0) return false;
        } catch (SQLException e) {
            System.err.println("[ERROR] 标记完成失败: " + e.getMessage());
            return false;
        }
        // 周期性任务：自动创建下一个实例
        if (!"NONE".equals(task.getRecurring())) {
            Task next = new Task(task.getTitle(), task.getDescription(),
                    computeNextDeadline(task.getDeadline(), task.getRecurring()),
                    task.getPriority(), task.getCategory());
            next.setRecurring(task.getRecurring());
            addTask(next);
        }
        return true;
    }

    private LocalDateTime computeNextDeadline(LocalDateTime current, String recurring) {
        switch (recurring) {
            case "DAILY":   return current.plusDays(1);
            case "WEEKLY":  return current.plusWeeks(1);
            case "MONTHLY": return current.plusMonths(1);
            default:        return current;
        }
    }

    public Task getById(int id) {
        String sql = "SELECT * FROM tasks WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] 查询任务失败: " + e.getMessage());
        }
        return null;
    }

    public List<Task> getOverdueTasks() {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE deadline < NOW() AND status = 'PENDING' ORDER BY deadline ASC";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("[ERROR] 查询逾期任务失败: " + e.getMessage());
        }
        return list;
    }

    public int[] getStats() {
        int[] stats = new int[4]; // [total, completed, pending, overdue]
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks");
            if (rs.next()) stats[0] = rs.getInt(1);
            rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks WHERE status='COMPLETED'");
            if (rs.next()) stats[1] = rs.getInt(1);
            rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks WHERE status='PENDING'");
            if (rs.next()) stats[2] = rs.getInt(1);
            rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks WHERE deadline < NOW() AND status='PENDING'");
            if (rs.next()) stats[3] = rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("[ERROR] 统计查询失败: " + e.getMessage());
        }
        return stats;
    }

    public List<String> getAllCategories() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM tasks ORDER BY category";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(rs.getString("category"));
        } catch (SQLException e) {
            System.err.println("[ERROR] 查询分类失败: " + e.getMessage());
        }
        return list;
    }

    private Task mapRow(ResultSet rs) throws SQLException {
        Task t = new Task();
        t.setId(rs.getInt("id"));
        t.setTitle(rs.getString("title"));
        t.setDescription(rs.getString("description"));
        Timestamp ts = rs.getTimestamp("deadline");
        if (ts != null) t.setDeadline(ts.toLocalDateTime());
        t.setPriority(rs.getString("priority"));
        t.setCategory(rs.getString("category"));
        t.setStatus(rs.getString("status"));
        t.setRecurring(rs.getString("recurring") == null ? "NONE" : rs.getString("recurring"));
        return t;
    }
}
