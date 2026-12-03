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
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Loads a video thumbnail associated with the exercise's verified source ID. */
final class ExerciseThumbnail extends JLabel {
    private static final Map<String, String> VIDEO_IDS = loadVideoIds();
    private static final Map<String, ImageIcon> ICON_CACHE = new ConcurrentHashMap<>();

    ExerciseThumbnail(String sourceId) {
        super("Image unavailable", SwingConstants.CENTER);
        setPreferredSize(new Dimension(148, 92));
        setMinimumSize(new Dimension(148, 92));
        setOpaque(true);
        setBackground(Theme.BACKGROUND);
        setForeground(Theme.MUTED);
        setFont(Theme.font(Font.PLAIN, 11));
        setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        setToolTipText("Thumbnail from a linked exercise video; an Internet connection is required.");
        String videoId = VIDEO_IDS.get(sourceId);
        if (videoId == null || videoId.isBlank() || java.awt.GraphicsEnvironment.isHeadless()) return;
        ImageIcon cached = ICON_CACHE.get(videoId);
        if (cached != null) {
            showIcon(cached);
            return;
        }
        setText("Loading image...");
        new SwingWorker<ImageIcon, Void>() {
            @Override protected ImageIcon doInBackground() throws Exception {
                URLConnection connection = URI.create("https://i.ytimg.com/vi/" + videoId
                        + "/mqdefault.jpg").toURL().openConnection();
                connection.setConnectTimeout(3500);
                connection.setReadTimeout(3500);
                try (InputStream stream = connection.getInputStream()) {
                    BufferedImage image = ImageIO.read(stream);
                    if (image == null) return null;
                    return new ImageIcon(image.getScaledInstance(146, 90, Image.SCALE_SMOOTH));
                }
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
