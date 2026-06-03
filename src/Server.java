import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dao.SubTaskDAO;
import dao.TaskDAO;
import entity.SubTask;
import entity.Task;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Server {
    private final TaskDAO dao;
    private final SubTaskDAO subDao;
    private final HttpServer server;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss]");

    public Server(int port) throws IOException {
        this.dao = new TaskDAO();
        this.subDao = new SubTaskDAO();
        dao.initTable();
        subDao.initTable();
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        setupRoutes();
        server.setExecutor(null);
    }

    private void setupRoutes() {
        server.createContext("/", this::handleStatic);
        server.createContext("/api/tasks", this::handleTasks);
        server.createContext("/api/tasks/complete", this::handleComplete);
        server.createContext("/api/stats", this::handleStats);
        server.createContext("/api/subtasks", this::handleSubTasks);
        server.createContext("/api/subtasks/toggle", this::handleSubTaskToggle);
    }

    private void handleStats(HttpExchange ex) throws IOException {
        if (!"GET".equals(ex.getRequestMethod())) { send405(ex); return; }
        int[] s = dao.getStats();
        String json = String.format("{\"total\":%d,\"completed\":%d,\"pending\":%d,\"overdue\":%d}", s[0], s[1], s[2], s[3]);
        sendJson(ex, 200, json);
    }

    private void handleComplete(HttpExchange ex) throws IOException {
        if (!"PUT".equals(ex.getRequestMethod())) { send405(ex); return; }
        Map<String, String> params = parseQuery(ex.getRequestURI());
        String sid = params.get("id");
        if (sid == null) { sendJson(ex, 400, "{\"error\":\"missing id\"}"); return; }
        int id = Integer.parseInt(sid);
        boolean ok = dao.markComplete(id);
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"not found\"}");
    }

    private void handleSubTasks(HttpExchange ex) throws IOException {
        try {
            switch (ex.getRequestMethod()) {
                case "GET": handleGetSubTasks(ex); break;
                case "POST": handlePostSubTask(ex); break;
                case "PUT": handlePutSubTask(ex); break;
                case "DELETE": handleDeleteSubTask(ex); break;
                default: send405(ex);
            }
        } catch (Exception e) {
            sendJson(ex, 500, "{\"error\":\"" + e.getMessage().replace("\"","'") + "\"}");
        }
    }

    private void handleGetSubTasks(HttpExchange ex) throws IOException {
        Map<String, String> p = parseQuery(ex.getRequestURI());
        String sid = p.get("taskId");
        if (sid == null) { sendJson(ex, 400, "{\"error\":\"missing taskId\"}"); return; }
        List<SubTask> list = subDao.getByTaskId(Integer.parseInt(sid));
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(list.get(i).toJson());
        }
        sb.append("]");
        sendJson(ex, 200, sb.toString());
    }

    private void handlePostSubTask(HttpExchange ex) throws IOException {
        String body = readBody(ex);
        String taskIdStr = extractString(body, "taskId");
        String title = extractString(body, "title");
        if (taskIdStr.isEmpty() || title.isEmpty()) { sendJson(ex, 400, "{\"error\":\"missing fields\"}"); return; }
        SubTask s = new SubTask(Integer.parseInt(taskIdStr), title);
        int id = subDao.add(s);
        sendJson(ex, id > 0 ? 201 : 500, id > 0 ? "{\"id\":" + id + "}" : "{\"error\":\"insert failed\"}");
    }

    private void handlePutSubTask(HttpExchange ex) throws IOException {
        Map<String, String> p = parseQuery(ex.getRequestURI());
        String sid = p.get("id");
        if (sid == null) { sendJson(ex, 400, "{\"error\":\"missing id\"}"); return; }
        String body = readBody(ex);
        String title = extractString(body, "title");
        if (title.isEmpty()) { sendJson(ex, 400, "{\"error\":\"missing title\"}"); return; }
        SubTask s = new SubTask();
        s.setId(Integer.parseInt(sid));
        s.setTitle(title);
        boolean ok = subDao.update(s);
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"not found\"}");
    }

    private void handleDeleteSubTask(HttpExchange ex) throws IOException {
        Map<String, String> p = parseQuery(ex.getRequestURI());
        String sid = p.get("id");
        if (sid == null) { sendJson(ex, 400, "{\"error\":\"missing id\"}"); return; }
        boolean ok = subDao.delete(Integer.parseInt(sid));
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"not found\"}");
    }

    private void handleSubTaskToggle(HttpExchange ex) throws IOException {
        if (!"PUT".equals(ex.getRequestMethod())) { send405(ex); return; }
        Map<String, String> p = parseQuery(ex.getRequestURI());
        String sid = p.get("id");
        if (sid == null) { sendJson(ex, 400, "{\"error\":\"missing id\"}"); return; }
        boolean ok = subDao.toggleComplete(Integer.parseInt(sid));
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"not found\"}");
    }

    private void handleTasks(HttpExchange ex) throws IOException {
        try {
            switch (ex.getRequestMethod()) {
                case "GET": handleGetTasks(ex); break;
                case "POST": handlePostTask(ex); break;
                case "PUT": handlePutTask(ex); break;
                case "DELETE": handleDeleteTask(ex); break;
                default: send405(ex);
            }
        } catch (Exception e) {
            sendJson(ex, 500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private void handleGetTasks(HttpExchange ex) throws IOException {
        Map<String, String> params = parseQuery(ex.getRequestURI());
        String filter = params.get("filter");
        List<Task> tasks;
        if ("today".equals(filter)) {
            tasks = dao.getTodayTasks();
        } else if ("overdue".equals(filter)) {
            tasks = dao.getOverdueTasks();
        } else {
            tasks = dao.getAllTasks();
        }
        sendJson(ex, 200, tasksToJson(tasks));
    }

    private void handlePostTask(HttpExchange ex) throws IOException {
        String body = readBody(ex);
        System.out.println("[DEBUG] POST body: " + body);
        Task t = parseTask(body);
        if (t == null) { sendJson(ex, 400, "{\"error\":\"json parse failed\"}"); return; }
        System.out.println("[DEBUG] Parsed task: " + t);
        int id = dao.addTask(t);
        if (id > 0) sendJson(ex, 201, "{\"id\":" + id + "}");
        else sendJson(ex, 500, "{\"error\":\"insert failed\"}");
    }

    private void handlePutTask(HttpExchange ex) throws IOException {
        Map<String, String> params = parseQuery(ex.getRequestURI());
        String sid = params.get("id");
        if (sid == null) { sendJson(ex, 400, "{\"error\":\"missing id\"}"); return; }
        int id = Integer.parseInt(sid);
        Task existing = dao.getById(id);
        if (existing == null) { sendJson(ex, 404, "{\"error\":\"not found\"}"); return; }
        String body = readBody(ex);
        Task updates = parseTask(body);
        if (updates == null) { sendJson(ex, 400, "{\"error\":\"invalid json\"}"); return; }
        existing.setTitle(updates.getTitle());
        existing.setDescription(updates.getDescription());
        existing.setDeadline(updates.getDeadline());
        existing.setPriority(updates.getPriority());
        existing.setCategory(updates.getCategory());
        existing.setRecurring(updates.getRecurring());
        boolean ok = dao.updateTask(existing);
        sendJson(ex, ok ? 200 : 500, ok ? "{\"ok\":true}" : "{\"error\":\"update failed\"}");
    }

    private void handleDeleteTask(HttpExchange ex) throws IOException {
        Map<String, String> params = parseQuery(ex.getRequestURI());
        String sid = params.get("id");
        if (sid == null) { sendJson(ex, 400, "{\"error\":\"missing id\"}"); return; }
        int id = Integer.parseInt(sid);
        boolean ok = dao.deleteTask(id);
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"not found\"}");
    }

    private static String webRoot = null;

    private static String findWebRoot() {
        if (webRoot != null) return webRoot;
        // 尝试当前目录
        if (Files.exists(Path.of("web/index.html"))) { webRoot = "web"; return webRoot; }
        // 尝试 app 子目录（jpackage 结构）
        if (Files.exists(Path.of("app/web/index.html"))) { webRoot = "app/web"; return webRoot; }
        // 尝试从 classpath 找
        try {
            java.io.File jarDir = new java.io.File(Server.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).getParentFile();
            Path p = Path.of(jarDir.getAbsolutePath(), "web/index.html");
            if (Files.exists(p)) { webRoot = new java.io.File(jarDir, "web").getAbsolutePath(); return webRoot; }
        } catch (Exception ignored) {}
        webRoot = "web"; // fallback
        return webRoot;
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if ("/".equals(path)) path = "/index.html";
        Path filePath = Path.of(findWebRoot(), path);
        if (Files.exists(filePath)) {
            String contentType = path.endsWith(".css") ? "text/css" :
                    path.endsWith(".js") ? "application/javascript" : "text/html; charset=utf-8";
            byte[] bytes = Files.readAllBytes(filePath);
            ex.getResponseHeaders().set("Content-Type", contentType);
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.getResponseBody().close();
        } else {
            String notFound = "<h1>404 Not Found</h1>";
            byte[] bytes = notFound.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.getResponseBody().close();
        }
    }

    private Task parseTask(String json) {
        try {
            Task t = new Task();
            t.setTitle(extractString(json, "title"));
            t.setDescription(extractString(json, "description"));
            String ds = extractString(json, "deadline");
            if (!ds.isEmpty()) t.setDeadline(LocalDateTime.parse(ds, FMT));
            String pri = extractString(json, "priority");
            t.setPriority(pri.isEmpty() ? "MEDIUM" : pri);
            String cat = extractString(json, "category");
            t.setCategory(cat.isEmpty() ? "默认" : cat);
            String rec = extractString(json, "recurring");
            t.setRecurring(rec.isEmpty() ? "NONE" : rec);
            return t;
        } catch (Exception e) {
            return null;
        }
    }

    private String extractString(String json, String key) {
        int i = json.indexOf("\"" + key + "\"");
        if (i < 0) return "";
        i = json.indexOf(":", i) + 1;
        while (i < json.length() && (json.charAt(i) == ' ' || json.charAt(i) == '\t')) i++;
        if (i >= json.length()) return "";
        if (json.charAt(i) == '"') {
            int j = json.indexOf("\"", i + 1);
            if (j < 0) return "";
            return json.substring(i + 1, j)
                    .replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n");
        } else {
            // number or boolean
            int j = i;
            while (j < json.length() && ",}] \t\n".indexOf(json.charAt(j)) < 0) j++;
            return json.substring(i, j);
        }
    }

    private String readBody(HttpExchange ex) throws IOException {
        InputStream is = ex.getRequestBody();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int n;
        while ((n = is.read(b)) > 0) buf.write(b, 0, n);
        return buf.toString(StandardCharsets.UTF_8);
    }

    private Map<String, String> parseQuery(URI uri) {
        Map<String, String> map = new HashMap<>();
        String query = uri.getRawQuery();
        if (query == null) return map;
        for (String pair : query.split("&")) {
            int idx = pair.indexOf("=");
            if (idx > 0) {
                map.put(URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8));
            }
        }
        return map;
    }

    private String tasksToJson(List<Task> tasks) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < tasks.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(tasks.get(i).toJson());
        }
        sb.append("]");
        return sb.toString();
    }

    private void sendJson(HttpExchange ex, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equals(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            return;
        }
        ex.sendResponseHeaders(code, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }

    private void send405(HttpExchange ex) throws IOException {
        sendJson(ex, 405, "{\"error\":\"method not allowed\"}");
    }

    public int getPort() { return server.getAddress().getPort(); }

    public void start() {
        server.start();
        System.out.println("============================================");
        System.out.println("  每日DDL计划管理 v2.0 (Web)");
        System.out.println("  服务已启动: http://localhost:" + getPort());
        System.out.println("============================================");
    }

    public void stop() {
        server.stop(0);
    }
}
