package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.Theme;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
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
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Displays a channel avatar asynchronously, with a readable offline fallback. */
final class CreatorAvatar extends JLabel {
    private static final int SIZE = 64;
    private static final Map<String, ImageIcon> CACHE = new ConcurrentHashMap<>();

    CreatorAvatar(String name, String channelUrl) {
        super(name.substring(0, 1).toUpperCase(Locale.ROOT), SwingConstants.CENTER);
        setPreferredSize(new Dimension(SIZE, SIZE));
        setMinimumSize(new Dimension(SIZE, SIZE));
        setFont(Theme.font(Font.BOLD, 23));
        setForeground(Theme.ACCENT);
        setToolTipText(name + " · channel avatar loads when online");
        String key = avatarKey(channelUrl);
        if (key == null || java.awt.GraphicsEnvironment.isHeadless()) return;
        ImageIcon cached = CACHE.get(key);
        if (cached != null) {
            showAvatar(cached);
            return;
        }
        new SwingWorker<ImageIcon, Void>() {
            @Override protected ImageIcon doInBackground() throws Exception {
                URLConnection connection = URI.create("https://unavatar.io/youtube/" + key)
                        .toURL().openConnection();
                connection.setConnectTimeout(4000);
                connection.setReadTimeout(4000);
                try (InputStream input = connection.getInputStream()) {
                    BufferedImage source = ImageIO.read(input);
                    if (source == null) return null;
                    BufferedImage circle = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D graphics = circle.createGraphics();
                    try {
                        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        graphics.setClip(new Ellipse2D.Float(0, 0, SIZE, SIZE));
                        int side = Math.min(source.getWidth(), source.getHeight());
                        int left = (source.getWidth() - side) / 2;
                        int top = (source.getHeight() - side) / 2;
                        graphics.drawImage(source, 0, 0, SIZE, SIZE,
                                left, top, left + side, top + side, null);
                    } finally {
                        graphics.dispose();
                    }
                    return new ImageIcon(circle);
                }
            }

            @Override protected void done() {
                try {
                    ImageIcon image = get();
                    if (image != null) {
                        CACHE.put(key, image);
                        showAvatar(image);
                    }
                } catch (Exception ignored) {
                    // Keep the initial badge when the image service is unavailable.
                }
            }
        }.execute();
    }

    private void showAvatar(ImageIcon image) {
        setText("");
        setIcon(image);
    }

    @Override protected void paintComponent(Graphics graphics) {
        if (getIcon() == null) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0xE7F4E9));
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            } finally {
                g.dispose();
            }
        }
        super.paintComponent(graphics);
    }

    static String avatarKey(String channelUrl) {
        String path = URI.create(channelUrl).getPath();
        if (path == null || path.isBlank()) return null;
        String key = path.substring(path.lastIndexOf('/') + 1).replaceFirst("^@", "");
        return key.matches("[A-Za-z0-9_-]+") ? key : null;
    }
}
