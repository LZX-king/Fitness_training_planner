package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.Theme;

import javax.imageio.ImageIO;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Paints channel avatars at display resolution and caches them between app launches. */
final class CreatorAvatar extends JLabel {
    private static final int SIZE = 64;
    private static final Path CACHE_DIR = Path.of("data", "avatar-cache");
    private static final Map<String, BufferedImage> IMAGES = new ConcurrentHashMap<>();
    private static final Map<String, CompletableFuture<BufferedImage>> LOADS =
            new ConcurrentHashMap<>();
    private BufferedImage avatar;

    CreatorAvatar(String name, String channelUrl) {
        super(name.substring(0, 1).toUpperCase(Locale.ROOT), SwingConstants.CENTER);
        setPreferredSize(new Dimension(SIZE, SIZE));
        setMinimumSize(new Dimension(SIZE, SIZE));
        setFont(Theme.font(Font.BOLD, 23));
        setForeground(Theme.ACCENT);
        setToolTipText(name + " · channel avatar loads when online");
        String key = avatarKey(channelUrl);
        if (key == null || java.awt.GraphicsEnvironment.isHeadless()) return;
        avatar = IMAGES.get(key);
        if (avatar != null) {
            setText("");
            return;
        }
        LOADS.computeIfAbsent(key, ignored -> CompletableFuture.supplyAsync(() -> loadAvatar(key)))
                .whenComplete((image, error) -> SwingUtilities.invokeLater(() -> {
                    if (error == null && image != null) {
                        IMAGES.put(key, image);
                        avatar = image;
                        setText("");
                        repaint();
                    } else {
                        LOADS.remove(key);
                    }
                }));
    }

    private static BufferedImage loadAvatar(String key) {
        Path cached = CACHE_DIR.resolve(key + ".png");
        if (Files.isRegularFile(cached)) {
            try {
                BufferedImage image = ImageIO.read(cached.toFile());
                if (image != null) return image;
            } catch (Exception ignored) {
                // Try the remote image if the local cache cannot be read.
            }
        }
        try {
            URLConnection connection = URI.create("https://unavatar.io/youtube/" + key)
                    .toURL().openConnection();
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            try (InputStream input = connection.getInputStream()) {
                BufferedImage source = ImageIO.read(input);
                if (source == null) return null;
                BufferedImage image = scaledCopy(source);
                try {
                    Files.createDirectories(CACHE_DIR);
                    ImageIO.write(image, "png", cached.toFile());
                } catch (Exception ignored) {
                    // A non-writable cache should not stop the avatar displaying.
                }
                return image;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static BufferedImage scaledCopy(BufferedImage source) {
        int side = Math.min(source.getWidth(), source.getHeight());
        int left = (source.getWidth() - side) / 2;
        int top = (source.getHeight() - side) / 2;
        int pixels = Math.min(256, side);
        BufferedImage image = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source, 0, 0, pixels, pixels, left, top, left + side, top + side, null);
        } finally {
            g.dispose();
        }
        return image;
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int side = Math.min(SIZE, Math.min(getWidth(), getHeight()));
            int x = (getWidth() - side) / 2;
            int y = (getHeight() - side) / 2;
            if (avatar == null) {
                g.setColor(new Color(0xE7F4E9));
                g.fillOval(x, y, side, side);
            } else {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                g.setClip(new Ellipse2D.Float(x, y, side, side));
                g.drawImage(avatar, x, y, side, side, null);
            }
        } finally {
            g.dispose();
        }
        if (avatar == null) super.paintComponent(graphics);
    }

    static String avatarKey(String channelUrl) {
        String path = URI.create(channelUrl).getPath();
        if (path == null || path.isBlank()) return null;
        String key = path.substring(path.lastIndexOf('/') + 1).replaceFirst("^@", "");
        return key.matches("[A-Za-z0-9_-]+") ? key : null;
    }
}
