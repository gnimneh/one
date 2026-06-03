import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class RoundCorners {
    public static void main(String[] args) throws Exception {
        String input = args.length > 0 ? args[0] :
            "D:/电脑管家迁移文件/xwechat_files/wxid_ow20nuh0eyde22_9ba5/temp/RWTemp/2026-06/9e20f478899dc29eb19741386f9343c8/7bb832ba68181b3c5e1f69b3856dafde.jpg";
        File in = new File(input);
        BufferedImage img = ImageIO.read(in);
        int w = img.getWidth(), h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int r = Math.min(w, h) / 3; // 圆角半径 = 短边的 1/3
        g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, r, r));
        g2.drawImage(img, 0, 0, null);
        g2.dispose();
        String outName = input.replace(".jpg", "_圆角.png");
        ImageIO.write(out, "png", new File(outName));
        System.out.println("[OK] " + outName);
    }
}
