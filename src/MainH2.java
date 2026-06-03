import java.awt.Desktop;
import java.net.URI;

public class MainH2 {
    public static void main(String[] args) throws Exception {
        int port = 8080;
        ServerH2 server = null;
        for (int i = 0; i < 10; i++) {
            try { server = new ServerH2(port + i); break; }
            catch (java.net.BindException e) { System.out.println("端口" + (port+i) + "被占用，尝试" + (port+i+1)); }
        }
        if (server == null) { System.err.println("无法绑定端口"); return; }
        server.start();
        try { Desktop.getDesktop().browse(new URI("http://localhost:" + server.getPort())); } catch (Exception ignored) {}
        System.out.println("按 Ctrl+C 停止");
    }
}
