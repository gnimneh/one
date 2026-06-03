import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

public class RemoveBg {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("用法: java -jar qbb.jar 图片1.jpg 图片2.png ...");
            System.out.println("拖拽图片到 qbb.bat 上即可自动去白底");
            return;
        }
        for (String path : args) {
            File in = new File(path);
            if (!in.exists()) { System.out.println("[SKIP] 文件不存在: " + path); continue; }
            String name = in.getName();
            String base = name.substring(0, name.lastIndexOf('.'));
            String outName = in.getParent() + File.separator + base + "_去底.png";

            BufferedImage img = ImageIO.read(in);
            int w = img.getWidth(), h = img.getHeight();
            boolean[][] bgMask = new boolean[w][h];

            // 外圈 2px 强制透明
            for (int x = 0; x < w; x++) for (int d = 0; d < 2; d++) { bgMask[x][d] = true; bgMask[x][h-1-d] = true; }
            for (int y = 2; y < h-2; y++) for (int d = 0; d < 2; d++) { bgMask[d][y] = true; bgMask[w-1-d][y] = true; }

            // 洪水填充
            ArrayDeque<int[]> q = new ArrayDeque<>();
            for (int x = 0; x < w; x++) { q.add(new int[]{x, 2}); q.add(new int[]{x, h-3}); }
            for (int y = 2; y < h-2; y++) { q.add(new int[]{2, y}); q.add(new int[]{w-3, y}); }
            while (!q.isEmpty()) {
                int[] p = q.poll();
                int x = p[0], y = p[1];
                if (x < 2 || x >= w-2 || y < 2 || y >= h-2 || bgMask[x][y]) continue;
                Color c = new Color(img.getRGB(x, y));
                if (c.getRed() > 220 && c.getGreen() > 220 && c.getBlue() > 220
                    && Math.abs(c.getRed()-c.getGreen()) < 30 && Math.abs(c.getGreen()-c.getBlue()) < 30) {
                    bgMask[x][y] = true;
                    q.add(new int[]{x+1, y}); q.add(new int[]{x-1, y});
                    q.add(new int[]{x, y+1}); q.add(new int[]{x, y-1});
                }
            }

            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (bgMask[x][y]) {
                        boolean nearEdge = false;
                        for (int dx = -1; dx <= 1 && !nearEdge; dx++)
                            for (int dy = -1; dy <= 1 && !nearEdge; dy++)
                                if (x+dx>=0&&x+dx<w && y+dy>=0&&y+dy<h && !bgMask[x+dx][y+dy]) nearEdge = true;
                        Color c = new Color(img.getRGB(x, y));
                        out.setRGB(x, y, new Color(c.getRed(), c.getGreen(), c.getBlue(), nearEdge ? 128 : 0).getRGB());
                    } else {
                        out.setRGB(x, y, img.getRGB(x, y));
                    }
                }
            }
            ImageIO.write(out, "png", new File(outName));
            System.out.println("[OK] " + outName);
        }
    }
}
