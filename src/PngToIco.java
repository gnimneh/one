import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class PngToIco {
    public static void main(String[] args) throws Exception {
        BufferedImage img = ImageIO.read(new File("C:/Users/lenovo/Desktop/7bb832ba68181b3c5e1f69b3856dafde_圆角.png"));
        // 生成 256x256, 128x128, 64x64, 48x48, 32x32, 16x16
        int[] sizes = {256, 128, 64, 48, 32, 16};
        ByteArrayOutputStream ico = new ByteArrayOutputStream();
        int dataOffset = 6 + sizes.length * 16;
        // ICO header
        ico.write(new byte[]{0, 0, 1, 0, (byte)sizes.length, 0}); // reserved=0, type=1(icon), count
        java.util.List<byte[]> pngs = new java.util.ArrayList<>();
        for (int s : sizes) {
            BufferedImage scaled = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, 0, 0, s, s, null); g.dispose();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(scaled, "png", baos);
            byte[] pngData = baos.toByteArray();
            pngs.add(pngData);
            // 目录项
            ico.write(s >= 256 ? 0 : s); // width (0 = 256)
            ico.write(s >= 256 ? 0 : s); // height
            ico.write(0); // palette
            ico.write(0); // reserved
            ico.write(new byte[]{1, 0}); // color planes
            ico.write(new byte[]{32, 0}); // bits per pixel
            ByteBuffer bb = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);
            bb.putInt(pngData.length); ico.write(bb.array()); // size
            bb.clear(); bb.putInt(dataOffset); ico.write(bb.array()); // offset
            dataOffset += pngData.length;
        }
        for (byte[] p : pngs) ico.write(p);
        try (FileOutputStream fos = new FileOutputStream("C:/Users/lenovo/Desktop/DDL2026_icon.ico")) {
            fos.write(ico.toByteArray());
        }
        System.out.println("[OK] ICO created with " + sizes.length + " sizes");
    }
}
