import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

// The SnakeLink logo, drawn with pure Java 2D code (AWT Graphics2D).
// Used as the window icon, the taskbar/dock icon, and the logo on the launcher screen.
public class AppIcon {

    public static BufferedImage create(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // rounded square background with a diagonal gradient
        g.setPaint(new GradientPaint(0, 0, new Color(20, 24, 60), size, size, new Color(90, 40, 140)));
        g.fillRoundRect(0, 0, size, size, size / 2, size / 2);

        // snake: circles placed along an "S" curve, getting bigger towards the head
        int n = 14;
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            double cx = size * (0.5 + 0.25 * Math.sin(2 * Math.PI * t));
            double cy = size * (0.2 + 0.6 * t);
            double r = size * (0.05 + 0.04 * t);
            g.setColor(i == n - 1 ? new Color(170, 255, 235) : new Color(0, 220, 170));
            g.fillOval((int) (cx - r), (int) (cy - r), (int) (2 * r), (int) (2 * r));
            if (i == n - 1) {                                   // eye on the head
                double er = size * 0.02;
                g.setColor(new Color(20, 24, 60));
                g.fillOval((int) (cx + size * 0.03 - er), (int) (cy - size * 0.015 - er),
                        (int) (2 * er), (int) (2 * er));
            }
        }

        // food
        double fr = size * 0.06;
        g.setColor(new Color(255, 70, 90));
        g.fillOval((int) (size * 0.78 - fr), (int) (size * 0.2 - fr), (int) (2 * fr), (int) (2 * fr));

        g.dispose();
        return img;
    }

    // several sizes so every OS can pick the best one
    public static List<BufferedImage> all() {
        return Arrays.asList(create(16), create(32), create(64), create(128), create(256));
    }
}
