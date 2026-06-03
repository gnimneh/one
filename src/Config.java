package app;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static String DB_URL = "jdbc:mysql://127.0.0.1:3306/root";
    public static String DB_USER = "root";
    public static String DB_PASSWORD = "x5";
    public static String MYSQL_HOME = "";
    public static int HTTP_PORT = 8080;

    static {
        // 尝试从配置文件读取
        Path cfgPath = Path.of("app.cfg");
        if (!Files.exists(cfgPath)) cfgPath = Path.of("app/app.cfg");
        if (Files.exists(cfgPath)) {
            try {
                Properties p = new Properties();
                p.load(Files.newBufferedReader(cfgPath));
                if (p.containsKey("db.url")) DB_URL = p.getProperty("db.url");
                if (p.containsKey("db.user")) DB_USER = p.getProperty("db.user");
                if (p.containsKey("db.password")) DB_PASSWORD = p.getProperty("db.password");
                if (p.containsKey("mysql.home")) MYSQL_HOME = p.getProperty("mysql.home");
                if (p.containsKey("http.port")) HTTP_PORT = Integer.parseInt(p.getProperty("http.port"));
                System.out.println("[OK] 已加载配置文件");
            } catch (Exception e) {
                System.out.println("[WARN] 配置文件读取失败，使用默认设置");
            }
        }
    }
}
