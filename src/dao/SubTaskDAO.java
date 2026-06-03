package dao;

import app.Config;
import entity.SubTask;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SubTaskDAO {
    private static String url() { return Config.DB_URL; }
    private static String user() { return Config.DB_USER; }
    private static String password() { return Config.DB_PASSWORD; }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url(), user(), password());
    }

    public void initTable() {
        String sql = "CREATE TABLE IF NOT EXISTS subtasks (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "task_id INT NOT NULL, " +
                "title VARCHAR(200) NOT NULL, " +
                "status ENUM('PENDING','COMPLETED') DEFAULT 'PENDING', " +
                "created_at DATETIME, " +
                "FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE" +
                ")";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            System.out.println("[OK] 子任务表已就绪");
        } catch (SQLException e) {
            System.err.println("[FATAL] 子任务表建表失败: " + e.getMessage());
        }
    }

    public List<SubTask> getByTaskId(int taskId) {
        List<SubTask> list = new ArrayList<>();
        String sql = "SELECT * FROM subtasks WHERE task_id=? ORDER BY id ASC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, taskId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] 查询子任务失败: " + e.getMessage());
        }
        return list;
    }

    public int add(SubTask s) {
        String sql = "INSERT INTO subtasks (task_id, title) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getTaskId());
            ps.setString(2, s.getTitle());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] 添加子任务失败: " + e.getMessage());
        }
        return -1;
    }

    public boolean update(SubTask s) {
        String sql = "UPDATE subtasks SET title=? WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getTitle());
            ps.setInt(2, s.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] 更新子任务失败: " + e.getMessage());
        }
        return false;
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM subtasks WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] 删除子任务失败: " + e.getMessage());
        }
        return false;
    }

    public boolean toggleComplete(int id) {
        SubTask s = getById(id);
        if (s == null) return false;
        String newStatus = "COMPLETED".equals(s.getStatus()) ? "PENDING" : "COMPLETED";
        String sql = "UPDATE subtasks SET status=? WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] 切换子任务状态失败: " + e.getMessage());
        }
        return false;
    }

    private SubTask getById(int id) {
        String sql = "SELECT * FROM subtasks WHERE id=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] 查询子任务失败: " + e.getMessage());
        }
        return null;
    }

    private SubTask mapRow(ResultSet rs) throws SQLException {
        SubTask s = new SubTask();
        s.setId(rs.getInt("id"));
        s.setTaskId(rs.getInt("task_id"));
        s.setTitle(rs.getString("title"));
        s.setStatus(rs.getString("status"));
        return s;
    }
}
