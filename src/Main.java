import app.Config;
import java.awt.Desktop;
import java.io.File;
import java.net.URI;

public class Main {
    public static void main(String[] args) throws Exception {
        try { Class.forName("com.mysql.jdbc.Driver"); }
        catch (ClassNotFoundException e) { System.err.println("[FATAL] MySQL JDBC驱动未找到"); return; }

        if (!Config.MYSQL_HOME.isEmpty()) startMySQL();

        int basePort = Config.HTTP_PORT;
        Server server = null;
        for (int i = 0; i < 10; i++) {
            try {
                server = new Server(basePort + i);
                break;
            } catch (java.net.BindException e) {
                System.out.println("端口 " + (basePort + i) + " 被占用，尝试 " + (basePort + i + 1) + "...");
            }
        }
        if (server == null) { System.err.println("无法绑定端口"); return; }

        server.start();
        try { Desktop.getDesktop().browse(new URI("http://localhost:" + server.getPort())); }
        catch (Exception ignored) {}

        System.out.println("按 Ctrl+C 停止服务");
    }

    private static void startMySQL() {
        File f = new File(Config.MYSQL_HOME + "/bin/mysqld.exe");
        if (!f.exists()) { System.out.println("[WARN] 未找到 MySQL，请手动启动"); return; }
        System.out.print("正在启动 MySQL... ");
        try {
            new ProcessBuilder(f.getAbsolutePath(), "--defaults-file=" + Config.MYSQL_HOME + "/my.ini")
                .directory(new File(Config.MYSQL_HOME + "/bin")).redirectErrorStream(true).start();
            for (int i = 0; i < 30; i++) {
                Thread.sleep(1000);
                try (java.sql.Connection c = java.sql.DriverManager.getConnection(Config.DB_URL, Config.DB_USER, Config.DB_PASSWORD)) {
                    System.out.println("OK!"); return;
                } catch (Exception e) { System.out.print("."); }
            }
            System.out.println(" 超时");
        } catch (Exception e) { System.out.println("失败: " + e.getMessage()); }
    }
}
r