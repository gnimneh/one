import java.sql.*;

public class MySQLTest {
    public static void main(String[] args) {
        String url = "jdbc:mysql://127.0.0.1:3306/root";
        String user = "root";
        String password = "x5";

        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            Class.forName("com.mysql.jdbc.Driver");
            conn = DriverManager.getConnection(url, user, password);
            System.out.println("[OK] Database connection successful!");

            stmt = conn.createStatement();

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS test_users (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(50) NOT NULL, " +
                    "email VARCHAR(100), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")");
            System.out.println("[OK] Table 'test_users' ready.");

            stmt.executeUpdate("INSERT INTO test_users (name, email) VALUES " +
                    "('Alice', 'alice@example.com'), " +
                    "('Bob', 'bob@example.com'), " +
                    "('Charlie', 'charlie@example.com')");
            System.out.println("[OK] Sample data inserted.");

            rs = stmt.executeQuery("SELECT * FROM test_users");
            System.out.println("\n--- test_users table content ---");
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String createdAt = rs.getString("created_at");
                System.out.printf("  ID=%d | Name=%s | Email=%s | Created=%s%n",
                        id, name, email, createdAt);
            }

            rs.close();
            stmt.executeUpdate("DELETE FROM test_users WHERE id > 0");

            System.out.println("\nAll tests passed!");

        } catch (ClassNotFoundException e) {
            System.err.println("[ERROR] JDBC driver not found: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("[ERROR] Database error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try { if (rs != null) rs.close(); } catch (Exception ignored) {}
            try { if (stmt != null) stmt.close(); } catch (Exception ignored) {}
            try { if (conn != null) conn.close(); } catch (Exception ignored) {}
        }
    }
}