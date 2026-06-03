package h2dao;

import entity.Task;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TaskDAO {
    private static final String URL = "jdbc:h2:file:" + System.getProperty("user.home").replace("\\", "/") + "/.ddl-data/ddl;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=TRUE";
    private static final String USER = "sa";
    private static final String PASS = "";

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    public void initTable() {
        String sql = "CREATE TABLE IF NOT EXISTS tasks (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "title VARCHAR(200) NOT NULL, " +
                "description VARCHAR(2000), " +
                "deadline VARCHAR(16) NOT NULL, " +
                "priority VARCHAR(10) DEFAULT 'MEDIUM', " +
                "category VARCHAR(50) DEFAULT '默认', " +
                "status VARCHAR(10) DEFAULT 'PENDING', " +
                "recurring VARCHAR(10) DEFAULT 'NONE', " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            System.out.println("[H2] 任务表已就绪");
        } catch (SQLException e) {
            System.err.println("[FATAL] H2 建表失败: " + e.getMessage());
        }
    }

    public List<Task> getTodayTasks() {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE SUBSTRING(deadline,1,10) = CURRENT_DATE() AND status = 'PENDING' ORDER BY deadline ASC";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return list;
    }

    public List<Task> getAllTasks() {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks ORDER BY deadline ASC";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return list;
    }

    public List<Task> getTasksByCategory(String category) {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE category = ? ORDER BY deadline ASC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapRow(rs)); }
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return list;
    }

    public List<Task> getTasksByPriority(String priority) {
        List<Task> list = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE priority = ? ORDER BY deadline ASC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, priority);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapRow(rs)); }
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return list;
    }

    public int addTask(Task task) {
        String sql = "INSERT INTO tasks (title, description, deadline, priority, category, recurring) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, task.getTitle());
            ps.setString(2, task.getDescription());
            ps.setString(3, task.getDeadlineStr());
            ps.setString(4, task.getPriority());
            ps.setString(5, task.getCategory());
            ps.setString(6, task.getRecurring());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return -1;
    }

    public boolean updateTask(Task task) {
        String sql = "UPDATE tasks SET title=?, description=?, deadline=?, priority=?, category=?, status=?, recurring=? WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, task.getTitle()); ps.setString(2, task.getDescription());
            ps.setString(3, task.getDeadlineStr()); ps.setString(4, task.getPriority());
            ps.setString(5, task.getCategory()); ps.setString(6, task.getStatus());
            ps.setString(7, task.getRecurring()); ps.setInt(8, task.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return false;
    }

    public boolean deleteTask(int id) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("DELETE FROM tasks WHERE id=?")) {
            ps.setInt(1, id); return ps.executeUpdate() > 0;
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return false;
    }

    public boolean markComplete(int id) {
        Task task = getById(id);
        if (task == null) return false;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("UPDATE tasks SET status='COMPLETED' WHERE id=?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() <= 0) return false;
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); return false; }
        if (!"NONE".equals(task.getRecurring())) {
            Task next = new Task(task.getTitle(), task.getDescription(), computeNext(task.getDeadline(), task.getRecurring()), task.getPriority(), task.getCategory());
            next.setRecurring(task.getRecurring());
            addTask(next);
        }
        return true;
    }

    private LocalDateTime computeNext(LocalDateTime cur, String rec) {
        switch (rec) { case "DAILY": return cur.plusDays(1); case "WEEKLY": return cur.plusWeeks(1); case "MONTHLY": return cur.plusMonths(1); default: return cur; }
    }

    public Task getById(int id) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM tasks WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return mapRow(rs); }
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return null;
    }

    public List<String> getAllCategories() {
        List<String> list = new ArrayList<>();
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT DISTINCT category FROM tasks ORDER BY category")) {
            while (rs.next()) list.add(rs.getString("category"));
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return list;
    }

    public List<Task> getOverdueTasks() {
        List<Task> list = new ArrayList<>();
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT * FROM tasks WHERE deadline < FORMATDATETIME(NOW(),'yyyy-MM-dd HH:mm') AND status = 'PENDING' ORDER BY deadline ASC")) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return list;
    }

    public int[] getStats() {
        int[] s = new int[4];
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks"); if (rs.next()) s[0] = rs.getInt(1);
            rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks WHERE status='COMPLETED'"); if (rs.next()) s[1] = rs.getInt(1);
            rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks WHERE status='PENDING'"); if (rs.next()) s[2] = rs.getInt(1);
            rs = stmt.executeQuery("SELECT COUNT(*) FROM tasks WHERE deadline < FORMATDATETIME(NOW(),'yyyy-MM-dd HH:mm') AND status='PENDING'"); if (rs.next()) s[3] = rs.getInt(1);
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return s;
    }

    private Task mapRow(ResultSet rs) throws SQLException {
        Task t = new Task();
        t.setId(rs.getInt("id")); t.setTitle(rs.getString("title"));
        t.setDescription(rs.getString("description"));
        String ds = rs.getString("deadline");
        if (ds != null) t.setDeadline(LocalDateTime.parse(ds, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        t.setPriority(rs.getString("priority")); t.setCategory(rs.getString("category"));
        t.setStatus(rs.getString("status"));
        String rec = rs.getString("recurring"); t.setRecurring(rec == null ? "NONE" : rec);
        return t;
    }
}
