package com.fitnessplanner.gui;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Window-wide, temporary celebration shown only after a session is saved. */
final class CelebrationOverlay extends JComponent {
    private static final Color[] CONFETTI = {
            new Color(0x42B883), new Color(0xF5B73B), new Color(0xE96974),
            new Color(0x5F96DB), new Color(0xAF7DD1), new Color(0xF17C48)};
    private static final int DURATION_MS = 6000;

    private final List<Piece> pieces = new ArrayList<>();
    private final Timer timer;
    private String encouragement = "";
    private int elapsedMs;

    CelebrationOverlay() {
        setOpaque(false);
        setFocusable(true);
        setVisible(false);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) { dismiss(); }
        });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "dismiss");
        getActionMap().put("dismiss", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { dismiss(); }
        });
        timer = new Timer(33, event -> {
            elapsedMs += 33;
            for (Piece piece : pieces) piece.advance(getWidth(), getHeight());
            repaint();
            if (elapsedMs >= DURATION_MS) dismiss();
        });
    }

    void showCelebration(String text) {
        encouragement = text == null ? "" : text;
        elapsedMs = 0;
        pieces.clear();
        Random random = new Random();
        int width = Math.max(getWidth(), 900);
        for (int i = 0; i < 130; i++) {
            pieces.add(new Piece(random.nextInt(width), -random.nextInt(500),
                    1.7 + random.nextDouble() * 3.7,
                    -1.2 + random.nextDouble() * 2.4,
                    random.nextDouble() * Math.PI,
                    CONFETTI[i % CONFETTI.length]));
        }
        setVisible(true);
        requestFocusInWindow();
        timer.restart();
        repaint();
    }

    private void dismiss() {
        timer.stop();
        setVisible(false);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(13, 25, 37, 110));
            g.fillRect(0, 0, getWidth(), getHeight());
            for (Piece piece : pieces) {
                Graphics2D strip = (Graphics2D) g.create();
                strip.translate(piece.x, piece.y);
                strip.rotate(piece.angle);
                strip.setColor(piece.color);
                strip.fillRoundRect(-4, -8, 8, 16, 3, 3);
                strip.dispose();
            }
            paintMessage(g);
        } finally {
            g.dispose();
        }
    }

    private void paintMessage(Graphics2D g) {
        int cardWidth = Math.min(570, Math.max(320, getWidth() - 48));
        int cardHeight = 220;
        int x = (getWidth() - cardWidth) / 2;
        int y = (getHeight() - cardHeight) / 2;
        g.setColor(new Color(0, 0, 0, 45));
        g.fillRoundRect(x + 5, y + 8, cardWidth, cardHeight, 28, 28);
        g.setColor(Color.WHITE);
        g.fillRoundRect(x, y, cardWidth, cardHeight, 28, 28);
        g.setColor(Theme.ACCENT);
        g.fillRoundRect(x, y, cardWidth, 9, 9, 9);

        g.setFont(Theme.font(Font.BOLD, 29));
        g.setColor(Theme.TEXT);
        drawCentered(g, "Session saved!", getWidth() / 2, y + 66);

        g.setFont(Theme.font(Font.PLAIN, 17));
        FontMetrics metrics = g.getFontMetrics();
        List<String> lines = wrap(encouragement, metrics, cardWidth - 64);
        int textY = y + 108;
        for (String line : lines) {
            drawCentered(g, line, getWidth() / 2, textY);
            textY += 25;
        }
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.MUTED);
        drawCentered(g, "Click anywhere or press Esc to continue", getWidth() / 2,
                y + cardHeight - 24);
    }

    private static void drawCentered(Graphics2D g, String text, int center, int baseline) {
        g.drawString(text, center - g.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    private static List<String> wrap(String text, FontMetrics metrics, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && metrics.stringWidth(candidate) > width) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    private static final class Piece {
        private double x;
        private double y;
        private final double speed;
        private final double drift;
        private double angle;
        private final Color color;

        private Piece(double x, double y, double speed, double drift, double angle, Color color) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.drift = drift;
            this.angle = angle;
            this.color = color;
        }

        private void advance(int width, int height) {
            x += drift;
            y += speed;
            angle += 0.06;
            if (y > height + 16) y = -16;
            if (x < -16) x = width + 16;
            if (x > width + 16) x = -16;
        }
    }
}
