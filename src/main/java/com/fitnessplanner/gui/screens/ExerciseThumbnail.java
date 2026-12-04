package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.Theme;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Loads a video thumbnail associated with the exercise's verified source ID. */
final class ExerciseThumbnail extends JLabel {
    private static final Map<String, String> VIDEO_IDS = loadVideoIds();
    private static final Map<String, ImageIcon> ICON_CACHE = new ConcurrentHashMap<>();
    private static final Path CACHE_DIR = Path.of("data", "thumbnail-cache");

    ExerciseThumbnail(String sourceId) {
        super("Image unavailable", SwingConstants.CENTER);
        setPreferredSize(new Dimension(148, 92));
        setMinimumSize(new Dimension(148, 92));
        setOpaque(true);
        setBackground(Theme.BACKGROUND);
        setForeground(Theme.MUTED);
        setFont(Theme.font(Font.PLAIN, 11));
        setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        setToolTipText("Thumbnail from a linked exercise video; cached after the first load.");
        String videoId = VIDEO_IDS.get(sourceId);
        if (videoId == null || videoId.isBlank() || java.awt.GraphicsEnvironment.isHeadless()) return;
        ImageIcon cached = ICON_CACHE.get(videoId);
        if (cached != null) {
            showIcon(cached);
            return;
        }
        setText("Loading image...");
        new SwingWorker<ImageIcon, Void>() {
            @Override protected ImageIcon doInBackground() {
                BufferedImage image = loadThumbnail(videoId);
                return image == null ? null : new ImageIcon(image);
            }

            @Override protected void done() {
                try {
                    ImageIcon icon = get();
                    if (icon != null) {
                        ICON_CACHE.put(videoId, icon);
                        showIcon(icon);
                    } else setText("Image unavailable");
                } catch (Exception e) {
                    setText("Image unavailable");
                }
            }
        }.execute();
    }

    private void showIcon(ImageIcon icon) {
        setText("");
        setIcon(icon);
    }

    /** Prefers the disk cache; otherwise fetches, scales and writes it back for next time. */
    private static BufferedImage loadThumbnail(String videoId) {
        Path cached = CACHE_DIR.resolve(videoId + ".png");
        if (Files.isRegularFile(cached)) {
            try {
                BufferedImage image = ImageIO.read(cached.toFile());
                if (image != null) return image;
            } catch (Exception ignored) {
                // Fall back to the remote image when the cache cannot be read.
            }
        }
        try {
            URLConnection connection = URI.create("https://i.ytimg.com/vi/" + videoId
                    + "/mqdefault.jpg").toURL().openConnection();
            connection.setConnectTimeout(3500);
            connection.setReadTimeout(3500);
            try (InputStream stream = connection.getInputStream()) {
                BufferedImage source = ImageIO.read(stream);
                if (source == null) return null;
                BufferedImage scaled = new BufferedImage(146, 90, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = scaled.createGraphics();
                try {
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g.setColor(Theme.BACKGROUND);
                    g.fillRect(0, 0, 146, 90);
                    g.drawImage(source, 0, 0, 146, 90, null);
                } finally {
                    g.dispose();
                }
                try {
                    Files.createDirectories(CACHE_DIR);
                    ImageIO.write(scaled, "png", cached.toFile());
                } catch (Exception ignored) {
                    // A non-writable cache should not stop the thumbnail displaying.
                }
                return scaled;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static Map<String, String> loadVideoIds() {
        Map<String, String> ids = new HashMap<>();
        try (InputStream stream = ExerciseThumbnail.class.getResourceAsStream(
                "/data/exercise_thumbnails.csv")) {
            if (stream == null) return Map.of();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream,
                    StandardCharsets.UTF_8))) {
                reader.readLine();
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(",", -1);
                    if (parts.length == 2 && !parts[1].isBlank()) ids.put(parts[0], parts[1]);
                }
            }
        } catch (java.io.IOException e) {
            return Map.of();
        }
        return Map.copyOf(ids);
    }
}
