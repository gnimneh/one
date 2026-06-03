package h2dao;

import entity.SubTask;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SubTaskDAO {
    private static final String URL = "jdbc:h2:file:" + System.getProperty("user.home").replace("\\", "/") + "/.ddl-data/ddl;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=TRUE";
    private static final String USER = "sa";
    private static final String PASS = "";

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    public void initTable() {
        String sql = "CREATE TABLE IF NOT EXISTS subtasks (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "task_id INT NOT NULL, " +
                "title VARCHAR(200) NOT NULL, " +
                "status VARCHAR(10) DEFAULT 'PENDING', " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE" +
                ")";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            System.out.println("[H2] 子任务表已就绪");
        } catch (SQLException e) {
            System.err.println("[FATAL] H2 子任务表失败: " + e.getMessage());
        }
    }

    public List<SubTask> getByTaskId(int taskId) {
        List<SubTask> list = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM subtasks WHERE task_id=? ORDER BY id ASC")) {
            ps.setInt(1, taskId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapRow(rs)); }
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return list;
    }

    public int add(SubTask s) {
        String sql = "INSERT INTO subtasks (task_id, title) VALUES (?, ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getTaskId()); ps.setString(2, s.getTitle());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return -1;
    }

    public boolean update(SubTask s) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("UPDATE subtasks SET title=? WHERE id=?")) {
            ps.setString(1, s.getTitle()); ps.setInt(2, s.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return false;
    }

    public boolean delete(int id) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("DELETE FROM subtasks WHERE id=?")) {
            ps.setInt(1, id); return ps.executeUpdate() > 0;
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return false;
    }

    public boolean toggleComplete(int id) {
        SubTask s = getById(id); if (s == null) return false;
        String ns = "COMPLETED".equals(s.getStatus()) ? "PENDING" : "COMPLETED";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("UPDATE subtasks SET status=? WHERE id=?")) {
            ps.setString(1, ns); ps.setInt(2, id); return ps.executeUpdate() > 0;
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return false;
    }

    private SubTask getById(int id) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM subtasks WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return mapRow(rs); }
        } catch (SQLException e) { System.err.println("[ERROR] " + e.getMessage()); }
        return null;
    }

    private SubTask mapRow(ResultSet rs) throws SQLException {
        SubTask s = new SubTask();
        s.setId(rs.getInt("id")); s.setTaskId(rs.getInt("task_id"));
        s.setTitle(rs.getString("title")); s.setStatus(rs.getString("status"));
        return s;
    }
}
